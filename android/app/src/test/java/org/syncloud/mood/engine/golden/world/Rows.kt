package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.store.Database
import java.time.Instant

object Rows {

    suspend fun keys(db: Database, sql: String): List<String> = db.read { connection ->
        connection.prepare(sql).use { st ->
            val out = mutableListOf<String>()
            while (st.step()) out += st.getText(0)
            out
        }
    }

    suspend fun settings(db: Database): List<KeyValue> = db.read { connection ->
        connection.prepare("SELECT key, value FROM settings ORDER BY key").use { st ->
            val out = mutableListOf<KeyValue>()
            while (st.step()) out += KeyValue(st.getText(0), st.getText(1))
            out
        }
    }

    suspend fun count(db: Database, sql: String): Int = db.read { connection ->
        connection.prepare(sql).use { st ->
            st.step()
            st.getLong(0).toInt()
        }
    }

    suspend fun schema(db: Database): List<SchemaRow> = db.read { connection ->
        connection.prepare("SELECT type, name, tbl_name, COALESCE(sql, '') FROM sqlite_master ORDER BY type, name").use { st ->
            val out = mutableListOf<SchemaRow>()
            while (st.step()) out += SchemaRow(st.getText(0), st.getText(1), st.getText(2), st.getText(3))
            out
        }
    }

    suspend fun mbids(db: Database): List<MbidRow> = db.read { connection ->
        connection.prepare("SELECT key, recording_mbid, artist_mbid, artist_name, updated_at FROM mbids ORDER BY key").use { st ->
            val out = mutableListOf<MbidRow>()
            while (st.step()) {
                out += MbidRow(
                    key = st.getText(0),
                    recordingMbid = st.getText(1),
                    artistMbid = st.getText(2),
                    artistName = st.getText(3),
                    updatedAt = Instant.ofEpochSecond(st.getLong(4)).toString(),
                )
            }
            out
        }
    }
}
