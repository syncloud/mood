package org.syncloud.mood.engine.storage

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.golden.world.StoreFixture
import org.syncloud.mood.engine.golden.world.WorldAssert
import org.syncloud.mood.engine.golden.world.WorldFiles
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.MbidEntry
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.Recommendation
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.recommend.Options
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.FileSpace
import org.syncloud.mood.engine.store.Schema
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.vector.Float16
import org.syncloud.mood.engine.vector.VectorCodec
import java.io.File
import java.time.Duration
import java.time.Instant

class HousekeepingTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val opened = mutableListOf<Database>()
    private val log = RecordingLog()

    @After
    fun close() = runBlocking {
        opened.forEach { it.close() }
    }

    @Test
    fun vectorsKeepLibraryPoolAndListenedSongsPlusTheNewestOthers() = runBlocking {
        val db = open()
        seedProtectedSongs(db)
        for (key in listOf("spotify:track:saved", "deezer:pooled", "spotify:track:liked")) putVector(db, key, OLD)
        for (i in 1..5) putVector(db, "deezer:$i", OLD.plus(Duration.ofDays(i.toLong())))

        housekeeping(db, Options(analysisCacheRows = 2)).clean(NOW, RUN)

        assertEquals(listOf("deezer:4", "deezer:5", "deezer:pooled", "spotify:track:liked", "spotify:track:saved"), keys(db, "SELECT key FROM vectors ORDER BY key"))
    }

    @Test
    fun featuresKeepLibraryAndPoolVectorKeysPlusTheNewestOthers() = runBlocking {
        val db = open()
        seedProtectedSongs(db)
        db.features.put(listOf(Features(key = "spotify:track:saved"), Features(key = "deezer:pooled"), Features(key = "spotify:track:liked")), OLD)
        for (i in 1..3) db.features.put(listOf(Features(key = "deezer:$i")), OLD.plus(Duration.ofDays(i.toLong())))

        housekeeping(db, Options(analysisCacheRows = 1)).clean(NOW, RUN)

        assertEquals(listOf("deezer:3", "deezer:pooled", "spotify:track:saved"), db.features.all().keys.sorted())
    }

    @Test
    fun songMetaKeepsLibraryAndPoolUrisPlusTheNewestOthers() = runBlocking {
        val db = open()
        seedProtectedSongs(db)
        for (uri in listOf("spotify:track:saved", "spotify:track:pooled", "deezer:pooled")) db.songMeta.put(SongMeta(uri = uri, checkedAt = OLD))
        for (i in 1..3) db.songMeta.put(SongMeta(uri = "spotify:track:$i", checkedAt = OLD.plus(Duration.ofDays(i.toLong()))))

        housekeeping(db, Options(analysisCacheRows = 1)).clean(NOW, RUN)

        assertEquals(listOf("spotify:track:3", "spotify:track:pooled", "spotify:track:saved"), db.songMeta.all().keys.sorted())
    }

    @Test
    fun likesUnlikesAndDislikesStayWhileListeningExpiresAfterAYear() = runBlocking {
        val db = open()
        val yearAgo = NOW.minus(Duration.ofDays(366))
        val recent = NOW.minus(Duration.ofDays(364))
        val kinds = listOf(EventKinds.PLAY, EventKinds.COMPLETE, EventKinds.SKIP, EventKinds.LIKE, EventKinds.UNLIKE, EventKinds.DISLIKE)
        db.events.add(kinds.map { event("spotify:track:old-$it", it, yearAgo) } + kinds.map { event("spotify:track:new-$it", it, recent) })

        housekeeping(db).clean(NOW, RUN)

        val left = db.events.all().map { it.uri }.sorted()
        val kept = listOf(EventKinds.LIKE, EventKinds.UNLIKE, EventKinds.DISLIKE).map { "spotify:track:old-$it" } + kinds.map { "spotify:track:new-$it" }
        assertEquals(kept.sorted(), left)
    }

    @Test
    fun recommendationsKeepTheLatestRunAndThoseInsideTheWindow() = runBlocking {
        val db = open()
        db.recommendations.save(
            listOf(
                Recommendation(uri = "spotify:track:old", runId = "old", createdAt = NOW.minus(Duration.ofDays(91))),
                Recommendation(uri = "spotify:track:recent", runId = "recent", createdAt = NOW.minus(Duration.ofDays(89))),
                Recommendation(uri = "spotify:track:latest", runId = RUN, createdAt = NOW),
            ),
        )

        housekeeping(db).clean(NOW, RUN)
        assertEquals(listOf("spotify:track:latest", "spotify:track:recent"), db.recommendations.all().map { it.uri }.sorted())

        housekeeping(db, Options(recommendationMaxAge = Duration.ZERO)).clean(NOW, RUN)
        assertEquals(listOf("spotify:track:latest"), db.recommendations.all().map { it.uri })
    }

    @Test
    fun aLatestRunOlderThanTheWindowIsStillKept() = runBlocking {
        val db = open()
        db.recommendations.save(listOf(Recommendation(uri = "spotify:track:a", runId = RUN, createdAt = NOW.minus(Duration.ofDays(200)))))

        housekeeping(db).clean(NOW, RUN)

        assertEquals(listOf("spotify:track:a"), db.recommendations.all().map { it.uri })
    }

    @Test
    fun failuresAndMusicBrainzIdsExpireAfterNinetyDays() = runBlocking {
        val db = open()
        db.vectors.markFailed("deezer:old", "no preview", NOW.minus(Duration.ofDays(91)))
        db.vectors.markFailed("deezer:new", "no preview", NOW.minus(Duration.ofDays(89)))
        db.mbids.put("isrc:OLD", MbidEntry("r", "a", "A", NOW.minus(Duration.ofDays(91))))
        db.mbids.put("isrc:NEW", MbidEntry("r", "a", "A", NOW.minus(Duration.ofDays(89))))

        housekeeping(db).clean(NOW, RUN)

        assertEquals(listOf("deezer:new"), keys(db, "SELECT key FROM vector_failures"))
        assertNull(db.mbids.get("isrc:OLD"))
        assertEquals("A", db.mbids.get("isrc:NEW")?.artistName)
    }

    @Test
    fun aPoolSongPrunedInThePassLosesItsVectorInTheSamePass() = runBlocking {
        val db = open()
        db.pool.upsert(listOf(PoolTrack(uri = "spotify:track:stale", name = "S", artist = "A", vectorKey = "deezer:stale")), NOW.minus(Duration.ofDays(31)))
        db.pool.upsert(listOf(PoolTrack(uri = "spotify:track:fresh", name = "F", artist = "B", vectorKey = "deezer:fresh")), NOW.minus(Duration.ofDays(1)))
        putVector(db, "deezer:stale", OLD)
        putVector(db, "deezer:fresh", OLD)

        housekeeping(db, Options(analysisCacheRows = 0)).clean(NOW, RUN)

        assertEquals(listOf("spotify:track:fresh"), db.pool.all().map { it.uri })
        assertEquals(listOf("deezer:fresh"), keys(db, "SELECT key FROM vectors"))
    }

    @Test
    fun aSongOnlyHeardOverAYearAgoLosesItsVectorInTheSamePass() = runBlocking {
        val db = open()
        db.events.add(listOf(event("spotify:track:heard", EventKinds.COMPLETE, NOW.minus(Duration.ofDays(400))), event("spotify:track:hated", EventKinds.DISLIKE, NOW.minus(Duration.ofDays(400)))))
        putVector(db, "spotify:track:heard", OLD)
        putVector(db, "spotify:track:hated", OLD)

        housekeeping(db, Options(analysisCacheRows = 0)).clean(NOW, RUN)

        assertEquals(listOf("spotify:track:hated"), keys(db, "SELECT key FROM vectors"))
    }

    @Test
    fun conversionToFloat16RunsOnceAndLeavesHalfRowsAlone() = runBlocking {
        val db = open()
        val singles = (0 until 5).map { "deezer:single$it" to floatArrayOf(0.1f * it, -0.3f, 1.7f) }
        for ((key, vector) in singles) insertSingle(db, key, vector)
        putVector(db, "deezer:half", NOW)
        val half = blob(db, "deezer:half")

        housekeeping(db, Options(vectorConversionBatch = 2)).clean(NOW, RUN)

        assertEquals(List(6) { DIMENSION * 2L }, keys(db, "SELECT length(vector) FROM vectors").map { it.toLong() })
        assertArrayEquals(half, blob(db, "deezer:half"))
        for ((key, vector) in singles) assertArrayEquals(key, FloatArray(DIMENSION) { Float16.round(vector[it]) }, db.vectors.get(key), 0f)
        assertEquals(Housekeeping.VECTORS_FLOAT16, db.settings.get(SettingKeys.VECTOR_FORMAT))

        insertSingle(db, "deezer:late", floatArrayOf(0.1f, 0.2f, 0.3f))
        housekeeping(db).clean(NOW, RUN)

        assertEquals(DIMENSION * 4L, keys(db, "SELECT length(vector) FROM vectors WHERE key = 'deezer:late'").single().toLong())
        assertArrayEquals(floatArrayOf(0.1f, 0.2f, 0.3f), db.vectors.get("deezer:late"), 0f)
    }

    @Test
    fun aNewDatabaseStartsInIncrementalVacuumMode() = runBlocking {
        val db = open()

        assertEquals(FileSpace.AUTO_VACUUM_INCREMENTAL, db.space.autoVacuum())
        assertEquals(Database.PAGE_SIZE, db.space.pageSize())
        housekeeping(db).clean(NOW, RUN)
        assertTrue(log.at(RecordingLog.INFO).none { it.message == "database rebuilt with incremental vacuum" })
        assertEquals(Housekeeping.LAYOUT, db.settings.get(SettingKeys.DATABASE_LAYOUT))
    }

    @Test
    fun incrementalVacuumShrinksTheFileAfterDeletes() = runBlocking {
        val db = open(EMBEDDING)
        for (i in 0 until 600) db.vectors.put("deezer:$i", "m", embedding(i), OLD.plusSeconds(i.toLong()))
        housekeeping(db).clean(NOW, RUN)
        val full = db.space.databaseBytes()

        housekeeping(db, Options(analysisCacheRows = 10)).clean(NOW, RUN)

        val trimmed = db.space.databaseBytes()
        assertEquals(10L, db.vectors.count())
        assertTrue("file went from $full to $trimmed bytes", trimmed * 4 < full)
        assertEquals(0L, pragma(db, "PRAGMA freelist_count"))
    }

    @Test
    fun anOldDatabaseIsConvertedThenRebuiltIntoIncrementalModeOnce() = runBlocking {
        val path = File(folder.newFolder(), "mood.db")
        legacyDatabase(path, 600)
        val db = open(EMBEDDING, path)
        assertEquals(0, db.space.autoVacuum())
        assertEquals(4096, db.space.pageSize())
        val before = db.space.databaseBytes()
        var asked = 0

        housekeeping(db, freeBytes = { asked++; Long.MAX_VALUE }).clean(NOW, RUN)

        val after = db.space.databaseBytes()
        assertEquals(FileSpace.AUTO_VACUUM_INCREMENTAL, db.space.autoVacuum())
        assertEquals(Database.PAGE_SIZE, db.space.pageSize())
        assertEquals("wal", journalMode(db))
        assertTrue("file went from $before to $after bytes", after * 10 < before * 6)
        assertEquals(listOf("storage pruned", "vectors stored as float16", "database rebuilt with incremental vacuum", "storage compacted"), log.at(RecordingLog.INFO).map { it.message })
        assertArrayEquals(FloatArray(EMBEDDING) { Float16.round(embedding(7)[it]) }, db.vectors.get("deezer:7"), 0f)

        housekeeping(db, freeBytes = { asked++; Long.MAX_VALUE }).clean(NOW, RUN)

        assertEquals(1, asked)
        assertEquals(listOf("storage pruned", "storage compacted"), log.at(RecordingLog.INFO).map { it.message }.drop(4))
    }

    @Test
    fun aFullAutoVacuumDatabaseTurnsIncrementalOnOpenAndIsStillRebuiltForItsPageSize() = runBlocking {
        val path = File(folder.newFolder(), "mood.db")
        legacyDatabase(path, 20, "FULL")
        val db = open(EMBEDDING, path)
        assertEquals(FileSpace.AUTO_VACUUM_INCREMENTAL, db.space.autoVacuum())
        assertEquals(4096, db.space.pageSize())

        housekeeping(db).clean(NOW, RUN)

        assertEquals(Database.PAGE_SIZE, db.space.pageSize())
        assertTrue(log.at(RecordingLog.INFO).any { it.message == "database rebuilt with incremental vacuum" })
        assertEquals(Housekeeping.LAYOUT, db.settings.get(SettingKeys.DATABASE_LAYOUT))
    }

    @Test
    fun tooLittleFreeSpacePostponesTheRebuild() = runBlocking {
        val path = File(folder.newFolder(), "mood.db")
        legacyDatabase(path, 20)
        val db = open(EMBEDDING, path)

        housekeeping(db, freeBytes = { db.space.file.length() }).clean(NOW, RUN)

        assertEquals(0, db.space.autoVacuum())
        assertEquals("", db.settings.get(SettingKeys.DATABASE_LAYOUT))
        assertEquals(Housekeeping.VECTORS_FLOAT16, db.settings.get(SettingKeys.VECTOR_FORMAT))
        assertEquals("not enough free space to rebuild the database, trying again after the next run", log.at(RecordingLog.WARN).single().message)

        housekeeping(db).clean(NOW, RUN)

        assertEquals(FileSpace.AUTO_VACUUM_INCREMENTAL, db.space.autoVacuum())
        assertEquals(Housekeeping.LAYOUT, db.settings.get(SettingKeys.DATABASE_LAYOUT))
    }

    @Test
    fun theGoEngineDatabaseKeepsItsVectorsThroughConversionAndRebuild() = runBlocking {
        val fixture = WorldFiles.load("store.json", StoreFixture.serializer())
        val path = File(folder.newFolder(), "mood.db")
        WorldFiles.copyDatabase(path)
        val db = open(WorldFiles.DIMENSION, path)

        housekeeping(db).clean(Instant.parse("2026-12-21T12:30:00Z"), RUN)

        assertEquals(FileSpace.AUTO_VACUUM_INCREMENTAL, db.space.autoVacuum())
        assertEquals(listOf(WorldFiles.DIMENSION * 2L), keys(db, "SELECT DISTINCT length(vector) FROM vectors").map { it.toLong() })
        for (v in fixture.vectors) {
            if (v.missing) assertNull(db.vectors.get(v.key)) else WorldAssert.storedVector("vector ${v.key}", v.vector, db.vectors.get(v.key))
        }
        assertEquals(fixture.poolCount, db.pool.all().size)
        assertEquals(fixture.events.size, db.events.all().size)
        assertEquals(fixture.recommendations.size, db.recommendations.all().size)
    }

    private fun open(dimension: Int = DIMENSION, path: File = File(folder.newFolder(), "mood.db")): Database =
        Database.open(BundledSQLiteDriver(), path.path, Dispatchers.IO, dimension).also { opened += it }

    private fun housekeeping(db: Database, options: Options = Options(), freeBytes: (File) -> Long = { Long.MAX_VALUE }): Housekeeping =
        Housekeeping(db, options, StorageMeter(db), freeBytes, log)

    private suspend fun seedProtectedSongs(db: Database) {
        db.library.replace(listOf(LibraryTrack(uri = "spotify:track:saved", name = "Saved", artist = "A")))
        db.pool.upsert(listOf(PoolTrack(uri = "spotify:track:pooled", name = "Pooled", artist = "B", vectorKey = "deezer:pooled")), NOW)
        db.events.add(listOf(event("spotify:track:liked", EventKinds.LIKE, NOW.minus(Duration.ofDays(500)))))
    }

    private suspend fun putVector(db: Database, key: String, at: Instant) {
        db.vectors.put(key, "m", floatArrayOf(0.25f, 0.5f, 1f), at)
    }

    private suspend fun insertSingle(db: Database, key: String, vector: FloatArray) {
        db.read { connection ->
            connection.prepare("INSERT INTO vectors (key, vector, model, created_at) VALUES (?, ?, 'm', ?)").use { st ->
                st.bindText(1, key)
                st.bindBlob(2, VectorCodec.encode(vector))
                st.bindLong(3, NOW.epochSecond)
                st.step()
            }
        }
    }

    private suspend fun blob(db: Database, key: String): ByteArray = db.read { connection ->
        connection.prepare("SELECT vector FROM vectors WHERE key = ?").use { st ->
            st.bindText(1, key)
            st.step()
            st.getBlob(0)
        }
    }

    private suspend fun keys(db: Database, sql: String): List<String> = db.read { connection ->
        connection.prepare(sql).use { st ->
            val out = mutableListOf<String>()
            while (st.step()) out += st.getText(0)
            out
        }
    }

    private suspend fun journalMode(db: Database): String = db.read { connection ->
        connection.prepare("PRAGMA journal_mode").use { st ->
            st.step()
            st.getText(0)
        }
    }

    private suspend fun pragma(db: Database, sql: String): Long = db.read { connection ->
        connection.prepare(sql).use { st ->
            st.step()
            st.getLong(0)
        }
    }

    private fun legacyDatabase(path: File, rows: Int, autoVacuum: String = "NONE") {
        val connection = BundledSQLiteDriver().open(path.path)
        try {
            connection.execSQL("PRAGMA page_size = 4096")
            connection.execSQL("PRAGMA auto_vacuum = $autoVacuum")
            connection.execSQL("PRAGMA journal_mode = WAL")
            Schema.statements.forEach { connection.execSQL(it) }
            connection.execSQL("BEGIN")
            connection.prepare("INSERT INTO vectors (key, vector, model, created_at) VALUES (?, ?, 'm', ?)").use { st ->
                for (i in 0 until rows) {
                    st.reset()
                    st.bindText(1, "deezer:$i")
                    st.bindBlob(2, VectorCodec.encode(embedding(i)))
                    st.bindLong(3, OLD.epochSecond + i)
                    st.step()
                }
            }
            connection.execSQL("COMMIT")
        } finally {
            connection.close()
        }
    }

    private fun embedding(seed: Int): FloatArray = FloatArray(EMBEDDING) { ((it * 31 + seed * 17) % 101) / 50f - 1f }

    private fun event(uri: String, kind: String, at: Instant): Event = Event(uri, uri.substringAfterLast(':'), "Artist", kind, 0, 0, at)

    private companion object {
        const val DIMENSION = 3
        const val EMBEDDING = 1280
        const val RUN = "2026-12-21T12:00:00Z"
        val NOW: Instant = Instant.parse("2026-12-21T12:00:00Z")
        val OLD: Instant = Instant.parse("2026-11-01T00:00:00Z")
    }
}
