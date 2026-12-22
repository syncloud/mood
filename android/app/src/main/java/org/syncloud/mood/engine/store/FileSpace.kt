package org.syncloud.mood.engine.store

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import java.io.File

class FileSpace(private val db: Database) {

    val file: File get() = File(db.path)

    suspend fun autoVacuum(): Int = db.read { connection -> number(connection, "PRAGMA auto_vacuum").toInt() }

    suspend fun pageSize(): Int = db.read { connection -> number(connection, "PRAGMA page_size").toInt() }

    suspend fun rebuild() {
        db.read { connection ->
            val journal = text(connection, "PRAGMA journal_mode = DELETE")
            check(journal == "delete") { "cannot leave WAL to rebuild the database, journal mode is $journal" }
            try {
                connection.execSQL("PRAGMA synchronous = FULL")
                connection.execSQL("PRAGMA page_size = ${Database.PAGE_SIZE}")
                connection.execSQL("PRAGMA auto_vacuum = INCREMENTAL")
                connection.execSQL("VACUUM")
            } finally {
                connection.execSQL("PRAGMA journal_mode = WAL")
                connection.execSQL("PRAGMA synchronous = NORMAL")
            }
        }
    }

    suspend fun releaseFreePages(): Long = db.read { connection ->
        val before = number(connection, "PRAGMA freelist_count")
        connection.prepare("PRAGMA incremental_vacuum").use { st ->
            while (st.step()) {}
        }
        connection.prepare("PRAGMA wal_checkpoint(TRUNCATE)").use { it.step() }
        before - number(connection, "PRAGMA freelist_count")
    }

    suspend fun databaseBytes(): Long = db.read { file.length() }

    suspend fun bytesOnDisk(): Long = db.read { files().sumOf { it.length() } }

    private fun files(): List<File> = listOf(file, File(db.path + WAL), File(db.path + SHM))

    private fun number(connection: SQLiteConnection, sql: String): Long =
        connection.prepare(sql).use { st ->
            st.step()
            st.getLong(0)
        }

    private fun text(connection: SQLiteConnection, sql: String): String =
        connection.prepare(sql).use { st ->
            st.step()
            st.getText(0)
        }

    companion object {
        const val AUTO_VACUUM_INCREMENTAL = 2
        private const val WAL = "-wal"
        private const val SHM = "-shm"
    }
}
