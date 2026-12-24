package org.syncloud.mood.engine.spotify

import org.syncloud.mood.engine.model.Token

interface TokenStore {
    suspend fun load(): Token?
    suspend fun save(token: Token)
    suspend fun clear()
}
