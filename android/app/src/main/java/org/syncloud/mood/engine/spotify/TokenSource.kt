package org.syncloud.mood.engine.spotify

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.model.Token
import java.time.Instant

class TokenSource(
    private val oauth: SpotifyOAuth,
    private val store: TokenStore,
    private val now: () -> Instant,
    private val log: EngineLog,
) : AccessTokenProvider {

    private val lock = Mutex()
    private val connected = MutableStateFlow(false)

    val connection: StateFlow<Boolean> = connected.asStateFlow()

    suspend fun isConnected(): Boolean = lock.withLock {
        val ok = store.load() != null
        connected.value = ok
        ok
    }

    suspend fun store(response: TokenResponse) {
        lock.withLock {
            store.save(
                Token(
                    accessToken = response.accessToken,
                    refreshToken = response.refreshToken,
                    expiresAt = now().plusSeconds(response.expiresIn.toLong()),
                ),
            )
            connected.value = true
        }
    }

    suspend fun clear() {
        lock.withLock {
            store.clear()
            connected.value = false
        }
    }

    override suspend fun token(): String = lock.withLock {
        val token = store.load() ?: throw NotConnectedException()
        if (now().isBefore(token.expiresAt.minusSeconds(60))) return@withLock token.accessToken
        val response = try {
            oauth.refresh(token.refreshToken)
        } catch (e: OAuthException) {
            if (!e.rejected()) throw e
            store.clear()
            connected.value = false
            log.warn("spotify refused the stored login, signed out", "error", e)
            throw NotConnectedException(LOGIN_REFUSED)
        }
        val refreshed = Token(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken.ifEmpty { token.refreshToken },
            expiresAt = now().plusSeconds(response.expiresIn.toLong()),
        )
        store.save(refreshed)
        refreshed.accessToken
    }

    private companion object {
        const val LOGIN_REFUSED = "Spotify no longer accepts this login, log in again"
    }
}
