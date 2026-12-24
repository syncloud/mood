package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.LibraryTrack
import java.time.Instant

class LibraryTable(private val db: Database) {

    suspend fun replace(tracks: List<LibraryTrack>) {
        db.transaction { connection ->
            connection.prepare("DELETE FROM library").use { it.step() }
            connection.prepare("INSERT OR REPLACE INTO library (uri, name, artist, isrc, duration_ms, added_at, weight, release_year) VALUES (?, ?, ?, ?, ?, ?, ?, ?)").use { st ->
                for (t in tracks) {
                    st.reset()
                    st.bindText(1, t.uri)
                    st.bindText(2, t.name)
                    st.bindText(3, t.artist)
                    st.bindText(4, t.isrc)
                    st.bindLong(5, t.durationMs.toLong())
                    st.bindLong(6, t.addedAt.epochSecond)
                    st.bindDouble(7, t.weight)
                    st.bindLong(8, t.releaseYear.toLong())
                    st.step()
                }
            }
        }
    }

    suspend fun all(): List<LibraryTrack> = db.read { connection ->
        connection.prepare("SELECT uri, name, artist, isrc, duration_ms, added_at, weight, release_year FROM library ORDER BY weight DESC").use { st ->
            val out = mutableListOf<LibraryTrack>()
            while (st.step()) {
                out += LibraryTrack(
                    uri = st.getText(0),
                    name = st.getText(1),
                    artist = st.getText(2),
                    isrc = st.getText(3),
                    durationMs = st.getLong(4).toInt(),
                    addedAt = Instant.ofEpochSecond(st.getLong(5)),
                    weight = st.getDouble(6),
                    releaseYear = st.getLong(7).toInt(),
                )
            }
            out
        }
    }
}
