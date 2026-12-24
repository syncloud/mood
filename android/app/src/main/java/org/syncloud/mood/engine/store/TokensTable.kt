package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.Token
import org.syncloud.mood.engine.spotify.TokenStore
import java.time.Instant

class TokensTable(private val db: Database) : TokenStore {

    override suspend fun load(): Token? = db.read { connection ->
        connection.prepare("SELECT access_token, refresh_token, expires_at FROM tokens WHERE id = 1").use { st ->
            if (st.step()) Token(st.getText(0), st.getText(1), Instant.ofEpochSecond(st.getLong(2))) else null
        }
    }

    override suspend fun save(token: Token) {
        db.transaction { connection ->
            connection.prepare("INSERT OR IGNORE INTO tokens (id, access_token, refresh_token, expires_at) VALUES (1, ?, ?, ?)").use { st ->
                st.bindText(1, token.accessToken)
                st.bindText(2, token.refreshToken)
                st.bindLong(3, token.expiresAt.epochSecond)
                st.step()
            }
            connection.prepare("UPDATE tokens SET access_token = ?, refresh_token = ?, expires_at = ? WHERE id = 1").use { st ->
                st.bindText(1, token.accessToken)
                st.bindText(2, token.refreshToken)
                st.bindLong(3, token.expiresAt.epochSecond)
                st.step()
            }
        }
    }

    override suspend fun clear() {
        db.read { connection -> connection.prepare("DELETE FROM tokens").use { it.step() } }
    }
}
