package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.Features
import java.time.Instant

class FeaturesTable(private val db: Database) {

    suspend fun put(features: List<Features>, now: Instant) {
        db.transaction { connection ->
            connection.prepare("INSERT OR REPLACE INTO features (key, relaxed, aggressive, happy, sad, danceability, acoustic, electronic, instrumental, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)").use { st ->
                for (f in features) {
                    st.reset()
                    st.bindText(1, f.key)
                    st.bindDouble(2, f.relaxed)
                    st.bindDouble(3, f.aggressive)
                    st.bindDouble(4, f.happy)
                    st.bindDouble(5, f.sad)
                    st.bindDouble(6, f.danceability)
                    st.bindDouble(7, f.acoustic)
                    st.bindDouble(8, f.electronic)
                    st.bindDouble(9, f.instrumental)
                    st.bindLong(10, now.epochSecond)
                    st.step()
                }
            }
        }
    }

    suspend fun keepCached(rows: Int): Long = db.transaction { connection ->
        RowChanges.counted(connection) {
            connection.prepare(KEEP_CACHED).use { st ->
                st.bindLong(1, rows.toLong())
                st.step()
            }
        }
    }

    suspend fun all(): MutableMap<String, Features> = db.read { connection ->
        connection.prepare("SELECT key, relaxed, aggressive, happy, sad, danceability, acoustic, electronic, instrumental FROM features").use { st ->
            val out = LinkedHashMap<String, Features>()
            while (st.step()) {
                val f = Features(
                    key = st.getText(0),
                    relaxed = st.getDouble(1),
                    aggressive = st.getDouble(2),
                    happy = st.getDouble(3),
                    sad = st.getDouble(4),
                    danceability = st.getDouble(5),
                    acoustic = st.getDouble(6),
                    electronic = st.getDouble(7),
                    instrumental = st.getDouble(8),
                )
                out[f.key] = f
            }
            out
        }
    }

    private companion object {
        const val KEEP_CACHED = "DELETE FROM features WHERE rowid IN (SELECT rowid FROM features " +
            "WHERE key NOT IN (SELECT uri FROM library) AND key NOT IN (SELECT vector_key FROM pool) " +
            "ORDER BY created_at DESC, rowid DESC LIMIT -1 OFFSET ?)"
    }
}
