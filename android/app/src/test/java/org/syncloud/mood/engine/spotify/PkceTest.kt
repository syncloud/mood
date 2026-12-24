package org.syncloud.mood.engine.spotify

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.syncloud.mood.engine.random.CountingBytes
import org.syncloud.mood.engine.random.SecureRandomBytes
import java.security.SecureRandom

class PkceTest {

    @get:Rule
    val server = MockWebServer()

    private fun oauth(): SpotifyOAuth =
        SpotifyOAuth("cid", "syncloud-mood://login", SpotifyOAuth.DEFAULT_AUTHORIZE_URL, server.url("/token").toString(), OkHttpClient())

    @Test
    fun challengeMatchesRfc7636() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", Pkce(CountingBytes()).challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test
    fun verifierIsRandomAndWithinSpecLength() {
        val allowed = Regex("^[A-Za-z0-9\\-._~]{43,128}$")
        val pkce = Pkce(SecureRandomBytes(SecureRandom()))
        val first = pkce.newVerifier()
        val second = pkce.newVerifier()

        assertTrue(first, allowed.matches(first))
        assertNotEquals(first, second)
    }

    @Test
    fun verifierEncodesSixtyFourBytesOfTheRandomSource() {
        val verifier = Pkce(CountingBytes()).newVerifier()

        assertEquals(86, verifier.length)
        assertTrue(verifier, verifier.startsWith("AAECAwQF"))
    }

    @Test
    fun authCodeUrlCarriesTheChallenge() {
        val url = oauth().authCodeUrl("st", "ch").toHttpUrl()

        assertEquals("cid", url.queryParameter("client_id"))
        assertEquals("st", url.queryParameter("state"))
        assertEquals("ch", url.queryParameter("code_challenge"))
        assertEquals("S256", url.queryParameter("code_challenge_method"))
        assertEquals("syncloud-mood://login", url.queryParameter("redirect_uri"))
        assertEquals(SpotifyOAuth.SCOPES.joinToString(" "), url.queryParameter("scope"))
    }

    @Test
    fun tokenRequestsSendTheClientIdWithoutASecret() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody(HttpBodies.load("spotify/token_a_r2.json"))) }
        val oauth = oauth()

        oauth.exchange("code", "v")
        oauth.refresh("r1")

        val requests = List(2) { server.takeRequest() }
        requests.forEach { assertNull(it.getHeader("Authorization")) }
        val forms = requests.map { FormFields.parse(it.body.readUtf8()) }
        forms.forEach { assertEquals("cid", it.clientId) }
        assertEquals("v", forms[0].codeVerifier)
        assertEquals("code", forms[0].code)
        assertEquals("syncloud-mood://login", forms[0].redirectUri)
        assertEquals("r1", forms[1].refreshToken)
        assertEquals("application/x-www-form-urlencoded", requests[0].getHeader("Content-Type"))
    }

    @Test
    fun aRejectedTokenRequestCarriesTheOAuthError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody(HttpBodies.load("spotify/error_invalid_grant.json")))

        val error = runCatching { oauth().exchange("code", "v") }.exceptionOrNull()

        assertTrue("$error", error is OAuthException)
        assertEquals("spotify oauth: HTTP 400 invalid_grant: Invalid authorization code", error!!.message)
        assertTrue((error as OAuthException).rejected())
    }
}
