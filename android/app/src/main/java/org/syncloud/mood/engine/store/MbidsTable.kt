package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.MbidEntry
import org.syncloud.mood.engine.recommend.MbidCache
import java.time.Instant

class MbidsTable(private val db: Database) : MbidCache {

    override suspend fun get(key: String): MbidEntry? = db.read { connection ->
        connection.prepare("SELECT recording_mbid, artist_mbid, artist_name, updated_at FROM mbids WHERE key = ?").use { st ->
            st.bindText(1, key)
            if (st.step()) MbidEntry(st.getText(0), st.getText(1), st.getText(2), Instant.ofEpochSecond(st.getLong(3))) else null
        }
    }

    suspend fun prune(before: Instant): Long = db.transaction { connection ->
        RowChanges.counted(connection) {
            connection.prepare("DELETE FROM mbids WHERE updated_at < ?").use { st ->
                st.bindLong(1, before.epochSecond)
                st.step()
            }
        }
    }

    override suspend fun put(key: String, entry: MbidEntry) {
        db.transaction { connection ->
            connection.prepare("INSERT OR IGNORE INTO mbids (key, recording_mbid, artist_mbid, artist_name, updated_at) VALUES (?, ?, ?, ?, ?)").use { st ->
                st.bindText(1, key)
                st.bindText(2, entry.recordingMbid)
                st.bindText(3, entry.artistMbid)
                st.bindText(4, entry.artistName)
                st.bindLong(5, entry.updatedAt.epochSecond)
                st.step()
            }
            connection.prepare("UPDATE mbids SET recording_mbid = ?, artist_mbid = ?, artist_name = ?, updated_at = ? WHERE key = ?").use { st ->
                st.bindText(1, entry.recordingMbid)
                st.bindText(2, entry.artistMbid)
                st.bindText(3, entry.artistName)
                st.bindLong(4, entry.updatedAt.epochSecond)
                st.bindText(5, key)
                st.step()
            }
        }
    }
}
