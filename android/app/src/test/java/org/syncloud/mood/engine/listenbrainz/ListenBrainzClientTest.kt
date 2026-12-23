package org.syncloud.mood.engine.listenbrainz

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.syncloud.mood.engine.spotify.HttpBodies
import org.syncloud.mood.engine.throttle.Throttle
import kotlin.time.Duration.Companion.milliseconds

class ListenBrainzClientTest {

    @get:Rule
    val server = MockWebServer()

    private fun client(): ListenBrainzClient =
        ListenBrainzClient(server.url("/").toString(), "SyncloudMood/test", OkHttpClient(), Throttle(1.milliseconds, System::nanoTime), sleep = {})

    private fun json(name: String): MockResponse = MockResponse().setBody(HttpBodies.load("listenbrainz/$name.json"))

    @Test
    fun similarRecordingsQuery() = runBlocking {
        server.enqueue(json("similar_recordings"))

        val recordings = client().similarRecordings("m1")

        val request = server.takeRequest()
        assertEquals("/similar-recordings/json", request.requestUrl!!.encodedPath)
        assertEquals("m1", request.requestUrl!!.queryParameter("recording_mbids"))
        assertEquals(ListenBrainzClient.SIMILAR_RECORDINGS_ALGORITHM, request.requestUrl!!.queryParameter("algorithm"))
        assertEquals("SyncloudMood/test", request.getHeader("User-Agent"))
        assertEquals(1, recordings.size)
        assertEquals("Pixies", recordings[0].artistCreditName)
        assertEquals(1242.0, recordings[0].score, 0.0)
    }

    @Test
    fun spotifyIdsFlatten() = runBlocking {
        server.enqueue(json("spotify_mapping"))

        assertEquals(listOf("a", "b"), client().spotifyIds("m"))
    }

    @Test
    fun missingAndEmptyAnswersAreNoResults() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404))
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setBody("null"))

        assertEquals(emptyList<SimilarArtist>(), client().similarArtists("a"))
        assertEquals(emptyList<SimilarArtist>(), client().similarArtists("a"))
        assertEquals(emptyList<SimilarArtist>(), client().similarArtists("a"))
    }
}
