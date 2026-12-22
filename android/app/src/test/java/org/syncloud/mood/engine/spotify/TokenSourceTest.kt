package org.syncloud.mood.engine.spotify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.model.Token
import java.time.Instant

class TokenSourceTest {

    @get:Rule
    val server = MockWebServer()

    private val log = RecordingLog()

    private fun oauth(clientId: String): SpotifyOAuth =
        SpotifyOAuth(clientId, "syncloud-mood://login", SpotifyOAuth.DEFAULT_AUTHORIZE_URL, server.url("/token").toString(), OkHttpClient())

    @Test
    fun refreshesAnExpiredToken() = runBlocking {
        server.enqueue(MockResponse().setBody(HttpBodies.load("spotify/token_a2.json")))
        val store = MemoryTokens()
        val now = Instant.parse("2026-12-17T12:00:00Z")
        val source = TokenSource(oauth("id"), store, { now }, log)
        source.store(TokenResponse(accessToken = "a1", refreshToken = "r1", expiresIn = 30))

        val token = source.token()

        val form = FormFields.parse(server.takeRequest().body.readUtf8())
        assertEquals("refresh_token", form.grantType)
        assertEquals("r1", form.refreshToken)
        assertEquals("a2", token)
        assertEquals("r1", store.token!!.refreshToken)
    }

    @Test
    fun keepsARotatedRefreshTokenAndClears() = runBlocking {
        server.enqueue(MockResponse().setBody(HttpBodies.load("spotify/token_a2_r2.json")))
        val store = MemoryTokens()
        val now = Instant.parse("2026-12-21T12:00:00Z")
        val source = TokenSource(oauth("cid"), store, { now }, log)
        source.store(TokenResponse(accessToken = "a1", refreshToken = "r1", expiresIn = 30))

        assertEquals("a2", source.token())
        assertEquals("r2", store.token!!.refreshToken)
        assertTrue(source.connection.value)

        source.clear()

        assertFalse(source.isConnected())
        assertFalse(source.connection.value)
    }

    @Test
    fun aFreshTokenIsUsedWithoutRefreshing() = runBlocking {
        val store = MemoryTokens()
        val now = Instant.parse("2026-12-21T12:00:00Z")
        val source = TokenSource(oauth("cid"), store, { now }, log)
        source.store(TokenResponse(accessToken = "a1", refreshToken = "r1", expiresIn = 3600))

        assertEquals("a1", source.token())
        assertEquals(0, server.requestCount)
        assertEquals(now.plusSeconds(3600), store.token!!.expiresAt)
    }

    @Test
    fun noStoredTokenIsNotConnected() = runBlocking {
        val source = TokenSource(oauth("cid"), MemoryTokens(), { Instant.EPOCH }, log)

        assertTrue(runCatching { source.token() }.exceptionOrNull() is NotConnectedException)
        assertFalse(source.isConnected())
    }

    @Test
    fun aRefusedRefreshSignsOutAndAsksForANewLogin() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody(HttpBodies.load("spotify/error_invalid_grant.json")))
        val store = MemoryTokens()
        val now = Instant.parse("2026-12-21T12:00:00Z")
        val source = TokenSource(oauth("cid"), store, { now }, log)
        source.store(TokenResponse(accessToken = "a1", refreshToken = "revoked", expiresIn = 30))

        val error = runCatching { source.token() }.exceptionOrNull()

        assertTrue("$error", error is NotConnectedException)
        assertEquals("Spotify no longer accepts this login, log in again", error!!.message)
        assertNull(store.token)
        assertFalse(source.connection.value)
        assertFalse(source.isConnected())
        assertEquals("spotify refused the stored login, signed out", log.at(RecordingLog.WARN).single().message)
    }

    @Test
    fun aRefreshThatFailsForAnotherReasonKeepsTheLogin() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        val store = MemoryTokens()
        val now = Instant.parse("2026-12-21T12:00:00Z")
        val source = TokenSource(oauth("cid"), store, { now }, log)
        source.store(TokenResponse(accessToken = "a1", refreshToken = "r1", expiresIn = 30))

        val error = runCatching { source.token() }.exceptionOrNull()

        assertTrue("$error", error is OAuthException)
        assertEquals("r1", store.token!!.refreshToken)
        assertTrue(source.connection.value)
    }

    @Test
    fun aLogoutDuringAConnectionCheckEndsDisconnected() = runBlocking {
        val now = Instant.parse("2026-12-21T12:00:00Z")
        val store = GatedTokens(Token("a1", "r1", now.plusSeconds(3600)))
        val source = TokenSource(oauth("cid"), store, { now }, log)
        val check = async(Dispatchers.Default) { source.isConnected() }
        store.loading.await()

        val logout = async(Dispatchers.Default) { source.clear() }
        withTimeoutOrNull(200) { logout.await() }
        store.gate.complete(Unit)
        check.await()
        logout.await()

        assertFalse(source.connection.value)
        assertFalse(source.isConnected())
    }
}
