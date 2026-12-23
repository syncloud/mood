package org.syncloud.mood.engine.spotify

import org.syncloud.mood.engine.model.Token

class MemoryTokens : TokenStore {

    var token: Token? = null

    override suspend fun load(): Token? = token

    override suspend fun save(token: Token) {
        this.token = token
    }

    override suspend fun clear() {
        token = null
    }
}
