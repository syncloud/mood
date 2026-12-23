package org.syncloud.mood.engine.store

import org.syncloud.mood.engine.model.Event
import java.time.Instant

class EventsTable(private val db: Database) {

    suspend fun add(events: List<Event>) {
        db.transaction { connection ->
            connection.prepare("INSERT OR IGNORE INTO events (uri, name, artist, kind, position_ms, duration_ms, at) VALUES (?, ?, ?, ?, ?, ?, ?)").use { st ->
                for (ev in events) {
                    st.reset()
                    st.bindText(1, ev.uri)
                    st.bindText(2, ev.name)
                    st.bindText(3, ev.artist)
                    st.bindText(4, ev.kind)
                    st.bindLong(5, ev.positionMs)
                    st.bindLong(6, ev.durationMs)
                    st.bindLong(7, ev.at.toEpochMilli())
                    st.step()
                }
            }
        }
    }

    suspend fun prune(kinds: List<String>, before: Instant): Long {
        if (kinds.isEmpty()) return 0
        val marks = kinds.joinToString(", ") { "?" }
        return db.transaction { connection ->
            RowChanges.counted(connection) {
                connection.prepare("DELETE FROM events WHERE kind IN ($marks) AND at < ?").use { st ->
                    kinds.forEachIndexed { i, kind -> st.bindText(i + 1, kind) }
                    st.bindLong(kinds.size + 1, before.toEpochMilli())
                    st.step()
                }
            }
        }
    }

    suspend fun all(): List<Event> = db.read { connection ->
        connection.prepare("SELECT uri, name, artist, kind, position_ms, duration_ms, at FROM events ORDER BY at").use { st ->
            val out = mutableListOf<Event>()
            while (st.step()) {
                out += Event(
                    uri = st.getText(0),
                    name = st.getText(1),
                    artist = st.getText(2),
                    kind = st.getText(3),
                    positionMs = st.getLong(4),
                    durationMs = st.getLong(5),
                    at = Instant.ofEpochMilli(st.getLong(6)),
                )
            }
            out
        }
    }
}
