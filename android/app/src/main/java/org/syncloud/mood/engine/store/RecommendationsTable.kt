package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.Recommendation
import java.time.Instant

class RecommendationsTable(private val db: Database) {

    suspend fun save(recommendations: List<Recommendation>) {
        db.transaction { connection ->
            connection.prepare("INSERT OR REPLACE INTO recommendations ($COLUMNS) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)").use { st ->
                for (rec in recommendations) {
                    st.reset()
                    st.bindText(1, rec.uri)
                    st.bindText(2, rec.name)
                    st.bindText(3, rec.artist)
                    st.bindText(4, rec.album)
                    st.bindText(5, rec.imageUrl)
                    st.bindText(6, rec.isrc)
                    st.bindDouble(7, rec.score)
                    st.bindText(8, rec.reason)
                    st.bindText(9, rec.runId)
                    st.bindLong(10, rec.position.toLong())
                    st.bindLong(11, rec.createdAt.epochSecond)
                    st.step()
                }
            }
        }
    }

    suspend fun keepRun(runId: String, since: Instant): Long = db.transaction { connection ->
        RowChanges.counted(connection) {
            connection.prepare("DELETE FROM recommendations WHERE run_id <> ? AND created_at < ?").use { st ->
                st.bindText(1, runId)
                st.bindLong(2, since.epochSecond)
                st.step()
            }
        }
    }

    suspend fun any(): Boolean = db.read { connection ->
        connection.prepare("SELECT 1 FROM recommendations LIMIT 1").use { it.step() }
    }

    suspend fun all(): List<Recommendation> = db.read { connection ->
        connection.prepare("SELECT $COLUMNS FROM recommendations").use { st ->
            val out = mutableListOf<Recommendation>()
            while (st.step()) {
                out += Recommendation(
                    uri = st.getText(0),
                    name = st.getText(1),
                    artist = st.getText(2),
                    album = st.getText(3),
                    imageUrl = st.getText(4),
                    isrc = st.getText(5),
                    score = st.getDouble(6),
                    reason = st.getText(7),
                    runId = st.getText(8),
                    position = st.getLong(9).toInt(),
                    createdAt = Instant.ofEpochSecond(st.getLong(10)),
                )
            }
            out
        }
    }

    private companion object {
        const val COLUMNS = "uri, name, artist, album, image_url, isrc, score, reason, run_id, position, created_at"
    }
}
