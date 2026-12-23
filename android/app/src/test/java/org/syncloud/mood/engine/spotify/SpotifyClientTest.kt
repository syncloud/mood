package org.syncloud.mood.engine.spotify

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.syncloud.mood.engine.http.EngineJson
import java.io.IOException

class SpotifyClientTest {

    @get:Rule
    val server = MockWebServer()

    private fun client(): SpotifyClient = SpotifyClient(server.url("/").toString(), OkHttpClient(), StaticTokens("t"), sleep = {})

    private fun json(name: String): MockResponse = MockResponse().setBody(HttpBodies.load("spotify/$name.json"))

    @Test
    fun retriesOn429() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "1"))
        server.enqueue(json("search_one"))

        val tracks = client().searchTracks("isrc:X", 50)

        assertEquals(1, tracks.size)
        assertEquals(2, server.requestCount)
        repeat(2) { assertEquals("Bearer t", server.takeRequest().getHeader("Authorization")) }
    }

    @Test
    fun capsSearchLimit() = runBlocking {
        server.enqueue(json("search_empty"))

        client().searchTracks("q", 50)

        assertEquals("10", server.takeRequest().requestUrl!!.queryParameter("limit"))
    }

    @Test
    fun pagesSavedTracks() = runBlocking {
        server.enqueue(json("saved_page_0"))
        server.enqueue(json("saved_page_50"))
        server.enqueue(json("saved_page_100"))

        val tracks = client().savedTracks(1000)

        assertEquals(120, tracks.size)
        assertEquals(listOf("0", "50", "100"), List(3) { server.takeRequest().requestUrl!!.queryParameter("offset") })
    }

    @Test
    fun returnsApiError() = runBlocking {
        server.enqueue(json("error_forbidden").setResponseCode(403))

        val error = runCatching { client().track("x") }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 403))
    }

    @Test
    fun replacePlaylistItemsChunks() = runBlocking {
        server.enqueue(json("snapshot"))
        server.enqueue(json("snapshot"))
        val uris = List(130) { "spotify:track:$it" }

        client().replacePlaylistItems("p1", uris)

        val first = server.takeRequest()
        val second = server.takeRequest()
        assertEquals(listOf("/playlists/p1/items", "/playlists/p1/items"), listOf(first.requestUrl!!.encodedPath, second.requestUrl!!.encodedPath))
        assertEquals(listOf("PUT", "POST"), listOf(first.method, second.method))
        val sizes = listOf(first, second).map { EngineJson.json.decodeFromString(PlaylistItemsRequest.serializer(), it.body.readUtf8()).uris.size }
        assertEquals(listOf(100, 30), sizes)
    }

    @Test
    fun playTracksSendsDeviceAndUris() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))

        client().playTracks("phone", listOf("spotify:track:a", "spotify:track:b"))

        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/me/player/play", request.requestUrl!!.encodedPath)
        assertEquals("phone", request.requestUrl!!.queryParameter("device_id"))
        val body = EngineJson.json.decodeFromString(PlayRequest.serializer(), request.body.readUtf8())
        assertEquals(listOf("spotify:track:a", "spotify:track:b"), body.uris)
    }

    @Test
    fun playTracksReportsNoActiveDevice() = runBlocking {
        server.enqueue(json("error_no_device").setResponseCode(404))

        val error = runCatching { client().playTracks("", listOf("spotify:track:a")) }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 404))
        assertEquals(
            "spotify /me/player/play: HTTP 404 Player command failed: No active device found (NO_ACTIVE_DEVICE)",
            error!!.message,
        )
    }

    @Test
    fun devices() = runBlocking {
        server.enqueue(json("devices"))

        val devices = client().devices()

        assertEquals("/me/player/devices", server.takeRequest().requestUrl!!.encodedPath)
        assertEquals(listOf(Device(id = "d1", isActive = true, name = "Pixel", type = "Smartphone")), devices)
    }

    @Test
    fun aReadIsRetriedAfterADroppedConnectionOrServerError() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json("devices"))

        val devices = client().devices()

        assertEquals(1, devices.size)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun creatingAPlaylistIsNotRepeatedAfterADroppedConnection() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        server.enqueue(json("playlist_created"))

        val error = runCatching { client().createPlaylist("Syncloud Mood", "picks") }.exceptionOrNull()

        assertTrue("$error", error is IOException)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun creatingAPlaylistIsNotRepeatedAfterAServerError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(502))
        server.enqueue(json("playlist_created"))

        val error = runCatching { client().createPlaylist("Syncloud Mood", "picks") }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 502))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun appendingPlaylistItemsIsNotRepeatedAfterAServerError() = runBlocking {
        server.enqueue(json("snapshot"))
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(json("snapshot"))

        val error = runCatching { client().replacePlaylistItems("p1", List(130) { "spotify:track:$it" }) }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 500))
        assertEquals(listOf("PUT", "POST"), List(server.requestCount) { server.takeRequest().method })
    }

    @Test
    fun aRateLimitedCreateIsRetriedBecauseSpotifyDidNotRunIt() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "1"))
        server.enqueue(json("playlist_created"))

        val playlist = client().createPlaylist("Syncloud Mood", "picks")

        assertEquals("pl9", playlist.id)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun aCreateReplyWithoutAPlaylistFails() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201))

        val error = runCatching { client().createPlaylist("Syncloud Mood", "picks") }.exceptionOrNull()

        assertTrue("$error", error is IllegalStateException)
        assertEquals(1, server.requestCount)
    }
}
