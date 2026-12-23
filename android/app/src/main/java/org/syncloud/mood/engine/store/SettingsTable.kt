package org.syncloud.mood.engine.store

class SettingsTable(private val db: Database) {

    suspend fun get(key: String): String = db.read { connection ->
        connection.prepare("SELECT value FROM settings WHERE key = ?").use { st ->
            st.bindText(1, key)
            if (st.step()) st.getText(0) else ""
        }
    }

    suspend fun set(key: String, value: String) {
        db.transaction { connection ->
            connection.prepare("INSERT OR IGNORE INTO settings (key, value) VALUES (?, ?)").use { st ->
                st.bindText(1, key)
                st.bindText(2, value)
                st.step()
            }
            connection.prepare("UPDATE settings SET value = ? WHERE key = ?").use { st ->
                st.bindText(1, value)
                st.bindText(2, key)
                st.step()
            }
        }
    }
}
