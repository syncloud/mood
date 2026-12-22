package org.syncloud.mood.engine.deezer

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.syncloud.mood.engine.spotify.HttpBodies
import org.syncloud.mood.engine.throttle.Throttle
import kotlin.time.Duration.Companion.milliseconds

class DeezerClientTest {

    @get:Rule
    val server = MockWebServer()

    private fun client(): DeezerClient = DeezerClient(server.url("/").toString(), OkHttpClient(), Throttle(1.milliseconds, System::nanoTime), sleep = {})

    private fun json(name: String): MockResponse = MockResponse().setBody(HttpBodies.load("deezer/$name.json"))

    @Test
    fun trackByIsrcNotFound() = runBlocking {
        server.enqueue(json("error_not_found"))

        assertNull(client().trackByIsrc("XX"))
        assertEquals("/track/isrc:XX", server.takeRequest().requestUrl!!.encodedPath)
    }

    @Test
    fun quotaErrorIsRetried() = runBlocking {
        server.enqueue(json("error_quota"))
        server.enqueue(json("track_karma"))

        val track = client().track(7)

        assertEquals("GBAYE9701368", track.isrc)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun searchTrackFallsBackToPlainQuery() = runBlocking {
        server.enqueue(json("tracks_empty"))
        server.enqueue(json("tracks_one"))

        val tracks = client().searchTrack("Ra\"diohead", "Karma Police", 5)

        assertEquals(1, tracks.size)
        val queries = List(2) { server.takeRequest().requestUrl!!.queryParameter("q") }
        assertEquals(listOf("artist:\"Radiohead\" track:\"Karma Police\"", "Radiohead Karma Police"), queries)
    }

    @Test
    fun anotherApiErrorIsReported() = runBlocking {
        repeat(4) { server.enqueue(json("error_quota")) }

        val error = runCatching { client().track(7) }.exceptionOrNull()

        assertTrue("$error", error is DeezerApiException && error.code == 4)
        assertEquals(4, server.requestCount)
    }

    @Test
    fun serverErrorsAreRetriedTwice() = runBlocking {
        repeat(3) { server.enqueue(MockResponse().setResponseCode(502)) }

        val error = runCatching { client().track(7) }.exceptionOrNull()

        assertEquals("deezer /track/7: HTTP 502", error?.message)
        assertEquals(3, server.requestCount)
    }
}
