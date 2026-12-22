package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.vector.VectorCodec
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

    suspend fun count(): Long = db.read { connection ->
        connection.prepare("SELECT COUNT(*) FROM vectors").use { st ->
            st.step()
            st.getLong(0)
        }
    }

    suspend fun convertSingles(limit: Int): Int = db.transaction { connection ->
        val rows = connection.prepare("SELECT rowid, vector FROM vectors WHERE length(vector) = ? LIMIT ?").use { st ->
            st.bindLong(1, format.singleBytes.toLong())
            st.bindLong(2, limit.toLong())
            val out = mutableListOf<Pair<Long, ByteArray>>()
            while (st.step()) out += Pair(st.getLong(0), st.getBlob(1))
            out
        }
        connection.prepare("UPDATE vectors SET vector = ? WHERE rowid = ?").use { st ->
            for ((rowid, blob) in rows) {
                st.reset()
                st.bindBlob(1, format.encode(VectorCodec.decode(blob)))
                st.bindLong(2, rowid)
                st.step()
            }
        }
        rows.size
    }

    suspend fun keepCached(rows: Int): Long = db.transaction { connection ->
        RowChanges.counted(connection) {
            connection.prepare(KEEP_CACHED).use { st ->
                st.bindLong(1, rows.toLong())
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

    suspend fun pruneFailures(before: Instant): Long = db.transaction { connection ->
        RowChanges.counted(connection) {
            connection.prepare("DELETE FROM vector_failures WHERE failed_at < ?").use { st ->
                st.bindLong(1, before.epochSecond)
                st.step()
            }
        }
    }

    private companion object {
        const val KEEP_CACHED = "DELETE FROM vectors WHERE rowid IN (SELECT rowid FROM vectors " +
            "WHERE key NOT IN (SELECT uri FROM library) AND key NOT IN (SELECT vector_key FROM pool) AND key NOT IN (SELECT uri FROM events) " +
            "ORDER BY created_at DESC, rowid DESC LIMIT -1 OFFSET ?)"
    }
}
