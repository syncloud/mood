package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.vector.VectorFormat
import java.time.Instant

class VectorsTable(private val db: Database, private val format: VectorFormat) {

    suspend fun get(key: String): FloatArray? {
        val blob = db.read { connection ->
            connection.prepare("SELECT vector FROM vectors WHERE key = ?").use { st ->
                st.bindText(1, key)
                if (st.step()) st.getBlob(0) else null
            }
        } ?: return null
        return format.decode(blob)
    }

    suspend fun put(key: String, model: String, vector: FloatArray, now: Instant) {
        val blob = format.encode(vector)
        db.transaction { connection ->
            connection.prepare("INSERT OR IGNORE INTO vectors (key, vector, model, created_at) VALUES (?, ?, ?, ?)").use { st ->
                st.bindText(1, key)
                st.bindBlob(2, blob)
                st.bindText(3, model)
                st.bindLong(4, now.epochSecond)
                st.step()
            }
            connection.prepare("UPDATE vectors SET vector = ?, model = ?, created_at = ? WHERE key = ?").use { st ->
                st.bindBlob(1, blob)
                st.bindText(2, model)
                st.bindLong(3, now.epochSecond)
                st.bindText(4, key)
                st.step()
            }
            connection.prepare("DELETE FROM features WHERE key = ?").use { st ->
                st.bindText(1, key)
                st.step()
            }
            connection.prepare("DELETE FROM vector_failures WHERE key = ?").use { st ->
                st.bindText(1, key)
                st.step()
            }
        }
    }

    suspend fun markFailed(key: String, reason: String, now: Instant) {
        db.transaction { connection ->
            connection.prepare("INSERT OR IGNORE INTO vector_failures (key, reason, failed_at) VALUES (?, ?, ?)").use { st ->
                st.bindText(1, key)
                st.bindText(2, reason)
                st.bindLong(3, now.epochSecond)
                st.step()
            }
            connection.prepare("UPDATE vector_failures SET reason = ?, failed_at = ? WHERE key = ?").use { st ->
                st.bindText(1, reason)
                st.bindLong(2, now.epochSecond)
                st.bindText(3, key)
                st.step()
            }
        }
    }

    suspend fun failedSince(key: String, since: Instant): Boolean = db.read { connection ->
        connection.prepare("SELECT failed_at FROM vector_failures WHERE key = ?").use { st ->
            st.bindText(1, key)
            st.step() && st.getLong(0) >= since.epochSecond
        }
    }
}
