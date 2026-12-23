package org.syncloud.mood.engine.spotify

import kotlinx.coroutines.CompletableDeferred
import org.syncloud.mood.engine.model.Token

class GatedTokens(private var token: Token?) : TokenStore {

    val loading = CompletableDeferred<Unit>()
    val gate = CompletableDeferred<Unit>()

    override suspend fun load(): Token? {
        val found = token
        loading.complete(Unit)
        gate.await()
        return found
    }

    override suspend fun save(token: Token) {
        this.token = token
    }

    override suspend fun clear() {
        token = null
    }
}
