package org.syncloud.mood.engine.spotify

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.syncloud.mood.engine.http.EngineJson
import org.syncloud.mood.engine.http.HttpFetch
import org.syncloud.mood.engine.http.QueryString
import java.io.IOException

class SpotifyOAuth(
    clientId: String,
    val redirectUri: String,
    private val authorizeUrl: String,
    private val tokenUrl: String,
    private val http: OkHttpClient,
) {

    @Volatile
    private var clientId: String = clientId

    fun clientId(): String = clientId

    fun setClientId(id: String) {
        clientId = id
    }

    fun configured(): Boolean = clientId() != ""

    fun authCodeUrl(state: String, challenge: String): String {
        val query = QueryString()
            .set("client_id", clientId())
            .set("response_type", "code")
            .set("redirect_uri", redirectUri)
            .set("state", state)
            .set("scope", SCOPES.joinToString(" "))
            .set("code_challenge_method", "S256")
            .set("code_challenge", challenge)
        return authorizeUrl + "?" + query.encode()
    }

    suspend fun exchange(code: String, verifier: String): TokenResponse = token(
        QueryString()
            .set("grant_type", "authorization_code")
            .set("code", code)
            .set("redirect_uri", redirectUri)
            .set("code_verifier", verifier),
    )

    suspend fun refresh(refreshToken: String): TokenResponse = token(
        QueryString()
            .set("grant_type", "refresh_token")
            .set("refresh_token", refreshToken),
    )

    private suspend fun token(form: QueryString): TokenResponse {
        form.set("client_id", clientId())
        val request = Request.Builder()
            .url(tokenUrl)
            .post(form.encode().encodeToByteArray().toRequestBody(FORM))
            .build()
        val reply = try {
            HttpFetch.fetch(http, request, BODY_LIMIT)
        } catch (e: IOException) {
            throw IOException("spotify oauth: ${e.message}", e)
        }
        val text = reply.text()
        if (reply.status != 200) {
            val body = runCatching { EngineJson.json.decodeFromString(OAuthErrorBody.serializer(), text) }.getOrDefault(OAuthErrorBody())
            throw OAuthException(reply.status, body.error, body.description)
        }
        return try {
            EngineJson.json.decodeFromString(TokenResponse.serializer(), text)
        } catch (e: RuntimeException) {
            throw IllegalStateException("spotify oauth: decode token: ${e.message}", e)
        }
    }

    companion object {
        const val DEFAULT_AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
        const val DEFAULT_TOKEN_URL = "https://accounts.spotify.com/api/token"
        private const val BODY_LIMIT = 1L shl 20
        private val FORM = "application/x-www-form-urlencoded".toMediaType()

        val SCOPES = listOf(
            "user-library-read",
            "user-library-modify",
            "user-top-read",
            "user-read-recently-played",
            "playlist-read-private",
            "playlist-modify-private",
            "playlist-modify-public",
            "user-read-playback-state",
            "user-modify-playback-state",
            "app-remote-control",
        )
    }
}
