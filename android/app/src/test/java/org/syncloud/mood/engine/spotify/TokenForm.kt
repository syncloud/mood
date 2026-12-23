package org.syncloud.mood.engine.spotify

data class TokenForm(
    val grantType: String = "",
    val code: String = "",
    val redirectUri: String = "",
    val codeVerifier: String = "",
    val refreshToken: String = "",
    val clientId: String = "",
)
