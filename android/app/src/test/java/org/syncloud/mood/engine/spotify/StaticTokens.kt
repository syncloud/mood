package org.syncloud.mood.engine.spotify

class StaticTokens(private val token: String) : AccessTokenProvider {

    override suspend fun token(): String = token
}
