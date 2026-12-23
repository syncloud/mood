package org.syncloud.mood.engine.store

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.syncloud.mood.engine.vector.VectorFormat

class Database private constructor(
    private val connection: SQLiteConnection,
    val path: String,
    private val io: CoroutineDispatcher,
    format: VectorFormat,
) {

    private val lock = Mutex()
    private var closed = false

    val settings = SettingsTable(this)
    val tokens = TokensTable(this)
    val vectors = VectorsTable(this, format)
    val library = LibraryTable(this)
    val events = EventsTable(this)
    val recommendations = RecommendationsTable(this)
    val features = FeaturesTable(this)
    val pool = PoolTable(this)
    val songMeta = SongMetaTable(this)
    val mbids = MbidsTable(this)
    val space = FileSpace(this)

    suspend fun <T> read(block: (SQLiteConnection) -> T): T = lock.withLock {
        check(!closed) { "database $path is closed" }
        withContext(io) { block(connection) }
    }

    suspend fun <T> transaction(block: (SQLiteConnection) -> T): T = read { connection ->
        connection.execSQL("BEGIN")
        val result = try {
            block(connection)
        } catch (e: Throwable) {
            try {
                connection.execSQL("ROLLBACK")
            } catch (rollback: Throwable) {
                e.addSuppressed(rollback)
            }
            throw e
        }
        connection.execSQL("COMMIT")
        result
    }

    suspend fun close() {
        lock.withLock {
            if (closed) return
            closed = true
            withContext(io) { connection.close() }
        }
    }

    companion object {

        const val PAGE_SIZE = 8192

        private val pragmas = listOf(
            "PRAGMA busy_timeout = 10000",
            "PRAGMA page_size = $PAGE_SIZE",
            "PRAGMA auto_vacuum = INCREMENTAL",
            "PRAGMA journal_mode = WAL",
            "PRAGMA synchronous = NORMAL",
            "PRAGMA temp_store = MEMORY",
        )

        fun open(driver: SQLiteDriver, path: String, io: CoroutineDispatcher, dimension: Int): Database {
            require(dimension > 0) { "vector dimension must be positive, got $dimension" }
            val connection = try {
                driver.open(path)
            } catch (e: Exception) {
                throw IllegalStateException("open $path: ${e.message}", e)
            }
            try {
                pragmas.forEach { connection.execSQL(it) }
                Schema.statements.forEach { connection.execSQL(it) }
            } catch (e: Exception) {
                connection.close()
                throw IllegalStateException("create schema in $path: ${e.message}", e)
            }
            return Database(connection, path, io, VectorFormat(dimension))
        }
    }
}
