package org.syncloud.mood.store

import android.net.Uri
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.engine.spotify.OAuthErrorBody
import org.syncloud.mood.engine.spotify.SpotifyOAuth
import org.syncloud.mood.engine.spotify.TokenResponse

class FakeAccounts(private val account: FakeAccount) : Route {

    override fun answer(request: RecordedRequest): MockResponse? {
        val url = request.requestUrl ?: return null
        return when (url.encodedPath) {
            AUTHORIZE -> authorize(request)
            TOKEN -> token(request)
            else -> null
        }
    }

    private fun authorize(request: RecordedRequest): MockResponse {
        val url = request.requestUrl!!
        val redirect = url.queryParameter("redirect_uri").orEmpty()
        val challenge = url.queryParameter("code_challenge").orEmpty()
        if (url.queryParameter("response_type") != "code" || url.queryParameter("code_challenge_method") != "S256" ||
            url.queryParameter("client_id").isNullOrBlank() || redirect.isBlank() || challenge.isBlank()
        ) {
            return Replies.status(400)
        }
        val target = Uri.parse(redirect).buildUpon()
            .appendQueryParameter("code", account.issueCode(challenge))
            .appendQueryParameter("state", url.queryParameter("state").orEmpty())
            .build()
        return Replies.redirect(target.toString())
    }

    private fun token(request: RecordedRequest): MockResponse {
        val form = ("http://form/?" + request.body.readUtf8()).toHttpUrl()
        return when (form.queryParameter("grant_type")) {
            "authorization_code" -> {
                val code = form.queryParameter("code").orEmpty()
                val verifier = form.queryParameter("code_verifier").orEmpty()
                if (account.redeem(code, verifier)) granted(REFRESH_TOKEN) else refused("the code or its verifier is wrong")
            }
            "refresh_token" -> {
                if (form.queryParameter("refresh_token") == REFRESH_TOKEN) granted(REFRESH_TOKEN) else refused("unknown refresh token")
            }
            else -> refused("unsupported grant type")
        }
    }

    private fun granted(refresh: String): MockResponse = Replies.json(
        TokenResponse.serializer(),
        TokenResponse(
            accessToken = account.issueToken(),
            tokenType = "Bearer",
            scope = SpotifyOAuth.SCOPES.joinToString(" "),
            expiresIn = TOKEN_SECONDS,
            refreshToken = refresh,
        ),
    )

    private fun refused(reason: String): MockResponse =
        Replies.json(OAuthErrorBody.serializer(), OAuthErrorBody("invalid_grant", reason), status = 400)

    companion object {
        const val AUTHORIZE = "/accounts/authorize"
        const val TOKEN = "/accounts/api/token"
        private const val REFRESH_TOKEN = "refresh-store-media"
        private const val TOKEN_SECONDS = 3600
    }
}
