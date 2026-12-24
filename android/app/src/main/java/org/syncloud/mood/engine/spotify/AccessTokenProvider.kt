package org.syncloud.mood.engine.spotify

fun interface AccessTokenProvider {
    suspend fun token(): String
}
