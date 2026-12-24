package org.syncloud.mood.engine.spotify

class OAuthException(
    val status: Int,
    val code: String,
    val description: String,
) : Exception("spotify oauth: HTTP $status $code: $description") {

    fun rejected(): Boolean = status == 400 || status == 401
}
