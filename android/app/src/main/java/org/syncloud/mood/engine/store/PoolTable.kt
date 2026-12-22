package org.syncloud.mood.engine.store

import androidx.sqlite.SQLiteConnection
import org.syncloud.mood.engine.model.PoolTrack
import java.time.Instant

class PoolTable(private val db: Database) {

    suspend fun upsert(tracks: List<PoolTrack>, now: Instant) {
        db.transaction { connection ->
            connection.prepare(INSERT).use { insert ->
                connection.prepare(UPDATE).use { update ->
                    for (t in tracks) {
                        insert.reset()
                        insert.bindText(1, t.uri)
                        insert.bindText(2, t.name)
                        insert.bindText(3, t.artist)
                        insert.bindText(4, t.album)
                        insert.bindText(5, t.imageUrl)
                        insert.bindText(6, t.isrc)
                        insert.bindText(7, t.vectorKey)
                        insert.bindText(8, t.via)
                        insert.bindLong(9, now.epochSecond)
                        insert.bindLong(10, t.releaseYear.toLong())
                        insert.step()
                        update.reset()
                        update.bindText(1, t.name)
                        update.bindText(2, t.artist)
                        update.bindText(3, t.album)
                        update.bindText(4, t.imageUrl)
                        update.bindText(5, t.isrc)
                        update.bindText(6, t.vectorKey)
                        update.bindText(7, t.via)
                        update.bindLong(8, now.epochSecond)
                        update.bindLong(9, t.releaseYear.toLong())
                        update.bindLong(10, t.releaseYear.toLong())
                        update.bindText(11, t.uri)
                        update.step()
                    }
                }
            }
        }
    }

    suspend fun prune(keepSince: Instant, maxRows: Int): Long = db.transaction { connection ->
        val before = totalChanges(connection)
        connection.prepare("DELETE FROM pool WHERE updated_at < ?").use { st ->
            st.bindLong(1, keepSince.epochSecond)
            st.step()
        }
        connection.prepare("DELETE FROM pool WHERE uri NOT IN (SELECT uri FROM pool ORDER BY updated_at DESC, rowid DESC LIMIT ?)").use { st ->
            st.bindLong(1, maxRows.toLong())
            st.step()
        }
        totalChanges(connection) - before
    }

    suspend fun all(): List<PoolTrack> = db.read { connection ->
        connection.prepare("SELECT uri, name, artist, album, image_url, isrc, vector_key, via, updated_at, release_year FROM pool").use { st ->
            val out = mutableListOf<PoolTrack>()
            while (st.step()) {
                out += PoolTrack(
                    uri = st.getText(0),
                    name = st.getText(1),
                    artist = st.getText(2),
                    album = st.getText(3),
                    imageUrl = st.getText(4),
                    isrc = st.getText(5),
                    vectorKey = st.getText(6),
                    via = st.getText(7),
                    updatedAt = Instant.ofEpochSecond(st.getLong(8)),
                    releaseYear = st.getLong(9).toInt(),
                )
            }
            out
        }
    }

    private fun totalChanges(connection: SQLiteConnection): Long =
        connection.prepare("SELECT total_changes()").use { st ->
            st.step()
            st.getLong(0)
        }

    private companion object {
        const val INSERT = "INSERT OR IGNORE INTO pool (uri, name, artist, album, image_url, isrc, vector_key, via, updated_at, release_year) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        const val UPDATE = "UPDATE pool SET name = ?, artist = ?, album = ?, image_url = ?, isrc = ?, vector_key = ?, via = ?, updated_at = ?, " +
            "release_year = CASE WHEN ? > 0 THEN ? ELSE release_year END WHERE uri = ?"
    }
}
