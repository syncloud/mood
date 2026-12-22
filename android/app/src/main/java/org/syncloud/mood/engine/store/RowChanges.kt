package org.syncloud.mood.engine.store

import androidx.sqlite.SQLiteConnection

object RowChanges {

    fun total(connection: SQLiteConnection): Long =
        connection.prepare("SELECT total_changes()").use { st ->
            st.step()
            st.getLong(0)
        }

    fun <T> counted(connection: SQLiteConnection, block: () -> T): Long {
        val before = total(connection)
        block()
        return total(connection) - before
    }
}
