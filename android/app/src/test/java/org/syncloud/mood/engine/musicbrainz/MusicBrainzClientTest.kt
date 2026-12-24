package org.syncloud.mood.engine.musicbrainz

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.syncloud.mood.engine.spotify.HttpBodies
import org.syncloud.mood.engine.throttle.Throttle
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MusicBrainzClientTest {

    @get:Rule
    val server = MockWebServer()

    private fun client(): MusicBrainzClient =
        MusicBrainzClient(server.url("/").toString(), "SyncloudMood/test", OkHttpClient(), Throttle(1.milliseconds, System::nanoTime), sleep = {})

    private fun json(name: String): MockResponse = MockResponse().setBody(HttpBodies.load("musicbrainz/$name.json"))

    @Test
    fun recordingsByIsrcRetriesWhenBusy() = runBlocking {
        server.enqueue(json("error_busy").setResponseCode(503))
        server.enqueue(json("isrc_karma"))

        val recordings = client().recordingsByIsrc("GBAYE9701368")

        assertEquals(1, recordings.size)
        assertEquals("a74b1b7f", recordings[0].firstArtist().id)
        repeat(2) {
            val request = server.takeRequest()
            assertEquals("SyncloudMood/test", request.getHeader("User-Agent"))
            assertEquals("application/json", request.getHeader("Accept"))
            assertEquals("/isrc/GBAYE9701368", request.requestUrl!!.encodedPath)
            assertEquals("artists", request.requestUrl!!.queryParameter("inc"))
        }
    }

    @Test
    fun recordingsByIsrcNotFound() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404))

        assertEquals(emptyList<Recording>(), client().recordingsByIsrc("XX"))
    }

    @Test
    fun searchArtistRequiresExactName() = runBlocking {
        server.enqueue(json("artists_radiohead"))

        val artist = client().searchArtist("radiohead")

        assertNotNull(artist)
        assertEquals("a", artist!!.id)
    }

    @Test
    fun backoffHonoursRetryAfterWithinCap() {
        assertEquals(750.milliseconds, MusicBrainzClient.backoff(1, Duration.ZERO))
        assertEquals(2.seconds, MusicBrainzClient.backoff(1, 2.seconds))
        assertEquals(MusicBrainzClient.MAX_RETRY_WAIT, MusicBrainzClient.backoff(7, 1.minutes))
    }

    @Test
    fun givesUpAfterMaxAttempts() = runBlocking {
        repeat(MusicBrainzClient.MAX_ATTEMPTS) { server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "1")) }

        val error = runCatching { client().recordingsByIsrc("X") }.exceptionOrNull()

        assertTrue("$error", error != null)
        assertEquals(MusicBrainzClient.MAX_ATTEMPTS, server.requestCount)
    }

    @Test
    fun searchRecordingsQuotesTitleAndArtist() = runBlocking {
        server.enqueue(json("recordings_kids"))

        val recordings = client().searchRecordings("The Offspring", "The Kids Aren't \"Alright\"")

        val url = server.takeRequest().requestUrl!!
        assertEquals("/recording", url.encodedPath)
        assertEquals("recording:\"The Kids Aren't Alright\" AND artist:\"The Offspring\"", url.queryParameter("query"))
        assertEquals("50", url.queryParameter("limit"))
        assertEquals("1998-11-17", recordings.single().firstReleaseDate)
    }
}
