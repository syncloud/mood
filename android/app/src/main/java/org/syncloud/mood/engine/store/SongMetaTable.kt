package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.SongMeta
import java.time.Instant

class SongMetaTable(private val db: Database) {

    suspend fun put(meta: SongMeta) {
        db.read { connection ->
            connection.prepare("INSERT OR REPLACE INTO song_meta (uri, deezer_id, rank, year, checked_at) VALUES (?, ?, ?, ?, ?)").use { st ->
                st.bindText(1, meta.uri)
                st.bindLong(2, meta.deezerId)
                st.bindLong(3, meta.rank.toLong())
                st.bindLong(4, meta.year.toLong())
                st.bindLong(5, meta.checkedAt.epochSecond)
                st.step()
            }
        }
    }

    suspend fun all(): MutableMap<String, SongMeta> = db.read { connection ->
        connection.prepare("SELECT uri, deezer_id, rank, year, checked_at FROM song_meta").use { st ->
            val out = LinkedHashMap<String, SongMeta>()
            while (st.step()) {
                val meta = SongMeta(
                    uri = st.getText(0),
                    deezerId = st.getLong(1),
                    rank = st.getLong(2).toInt(),
                    year = st.getLong(3).toInt(),
                    checkedAt = Instant.ofEpochSecond(st.getLong(4)),
                )
                out[meta.uri] = meta
            }
            out
        }
    }

    suspend fun clear() {
        db.read { connection -> connection.prepare("DELETE FROM song_meta").use { it.step() } }
    }

    suspend fun keepCached(rows: Int): Long = db.transaction { connection ->
        RowChanges.counted(connection) {
            connection.prepare(KEEP_CACHED).use { st ->
                st.bindLong(1, rows.toLong())
                st.step()
            }
        }
    }

    private companion object {
        const val KEEP_CACHED = "DELETE FROM song_meta WHERE rowid IN (SELECT rowid FROM song_meta " +
            "WHERE uri NOT IN (SELECT uri FROM library) AND uri NOT IN (SELECT uri FROM pool) " +
            "ORDER BY checked_at DESC, rowid DESC LIMIT -1 OFFSET ?)"
    }
}
