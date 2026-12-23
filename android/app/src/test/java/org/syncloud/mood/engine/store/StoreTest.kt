package org.syncloud.mood.engine.store

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.model.MbidEntry
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.Recommendation
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.model.Token
import java.io.File
import java.time.Instant

class StoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val opened = mutableListOf<Database>()

    @After
    fun close() = runBlocking {
        opened.forEach { it.close() }
    }

    private fun open(path: String = File(folder.root, "mood.db").path): Database =
        Database.open(BundledSQLiteDriver(), path, Dispatchers.IO, DIMENSION).also { opened += it }

    @Test
    fun eventsAreIdempotent() = runBlocking {
        val db = open()
        val at = Instant.parse("2026-12-17T20:00:00Z")
        val ev = Event("spotify:track:a", "A", "X", EventKinds.SKIP, 1000, 200000, at)

        db.events.add(listOf(ev, ev))
        db.events.add(listOf(ev))

        val all = db.events.all()
        assertEquals(1, all.size)
        assertEquals(at, all[0].at)
        assertEquals(EventKinds.SKIP, all[0].kind)
    }

    @Test
    fun eventsKeepMillisecondsAndComeBackInTimeOrder() = runBlocking {
        val db = open()
        val later = Event("spotify:track:b", "B", "Y", EventKinds.LIKE, 0, 0, Instant.parse("2026-12-17T20:00:01.250Z"))
        val earlier = Event("spotify:track:a", "A", "X", EventKinds.PLAY, 5, 9, Instant.parse("2026-12-17T20:00:00.125Z"))

        db.events.add(listOf(later, earlier))

        assertEquals(listOf(earlier, later), db.events.all())
    }

    @Test
    fun vectorsRoundTripAndFailures() = runBlocking {
        val db = open()
        val now = Instant.parse("2026-12-17T12:00:00Z")

        db.vectors.markFailed("k", "no preview", now)
        assertTrue(db.vectors.failedSince("k", now.minusSeconds(3600)))
        assertFalse(db.vectors.failedSince("k", now.plusSeconds(1)))

        db.features.put(listOf(Features(key = "k", relaxed = 0.5)), now)
        db.vectors.put("k", "m", floatArrayOf(1f, 2f, 3f), now)

        assertArrayEquals(floatArrayOf(1f, 2f, 3f), db.vectors.get("k"), 0f)
        assertFalse("a successful put clears the failure", db.vectors.failedSince("k", now.minusSeconds(3600)))
        assertTrue("a new vector drops the old features", db.features.all().isEmpty())
        assertNull(db.vectors.get("missing"))
    }

    @Test
    fun tokensAndSettings() = runBlocking {
        val db = open()
        assertNull(db.tokens.load())

        val token = Token("a", "r", Instant.ofEpochSecond(1800000000))
        db.tokens.save(token)
        assertEquals(token, db.tokens.load())
        db.tokens.save(token.copy(accessToken = "b"))
        assertEquals("b", db.tokens.load()!!.accessToken)
        db.tokens.clear()
        assertNull(db.tokens.load())

        assertEquals("", db.settings.get("missing"))
        db.settings.set("k", "1")
        db.settings.set("k", "2")
        assertEquals("2", db.settings.get("k"))
    }

    @Test
    fun aNewerRecommendationOfTheSameSongReplacesIt() = runBlocking {
        val db = open()
        val now = Instant.parse("2026-12-17T12:00:00Z")
        db.recommendations.save(
            listOf(
                Recommendation(uri = "spotify:track:2", name = "B", runId = "r1", position = 1, createdAt = now),
                Recommendation(uri = "spotify:track:1", name = "A", runId = "r1", position = 0, createdAt = now),
                Recommendation(uri = "spotify:track:3", name = "C", runId = "r2", position = 0, createdAt = now),
            ),
        )
        db.recommendations.save(listOf(Recommendation(uri = "spotify:track:1", name = "A2", runId = "r3", createdAt = now)))

        val all = db.recommendations.all()
        assertEquals(3, all.size)
        val replaced = all.single { it.uri == "spotify:track:1" }
        assertEquals("A2", replaced.name)
        assertEquals("r3", replaced.runId)
    }

    @Test
    fun featuresAndPoolYearsSurviveAReopen() = runBlocking {
        val path = File(folder.root, "reopen.db").path
        val db = Database.open(BundledSQLiteDriver(), path, Dispatchers.IO, DIMENSION)
        val now = Instant.ofEpochSecond(200)
        db.features.put(listOf(Features(key = "k", relaxed = 0.1, acoustic = 0.2, electronic = 0.3, instrumental = 0.4)), now)
        val f = db.features.all().getValue("k")
        assertEquals(0.4, f.instrumental, 0.0)
        assertEquals(0.3, f.electronic, 0.0)
        assertEquals(0.2, f.acoustic, 0.0)

        db.pool.upsert(listOf(PoolTrack(uri = "spotify:track:p", name = "P", artist = "Y", vectorKey = "deezer:1", releaseYear = 2001)), now)
        db.pool.upsert(listOf(PoolTrack(uri = "spotify:track:p", name = "P", artist = "Y", vectorKey = "deezer:1")), now)
        val pool = db.pool.all()
        assertEquals("a later write without a year must keep the known year", 2001, pool.single().releaseYear)
        assertEquals(1, db.pool.all().size)
        db.close()

        val reopened = open(path)
        assertEquals(1, reopened.features.all().size)
    }

    @Test
    fun songMetaRoundTrip() = runBlocking {
        val db = open()
        val checked = Instant.parse("2026-12-19T12:00:00Z")

        db.songMeta.put(SongMeta("spotify:track:a", 7, 123456, 1997, checked))
        db.songMeta.put(SongMeta("spotify:track:a", 7, 200000, 1997, checked.plusSeconds(3600)))

        val all = db.songMeta.all()
        assertEquals(1, all.size)
        assertEquals(SongMeta("spotify:track:a", 7, 200000, 1997, checked.plusSeconds(3600)), all["spotify:track:a"])
        db.songMeta.clear()
        assertTrue(db.songMeta.all().isEmpty())
    }

    @Test
    fun mbidsRoundTrip() = runBlocking {
        val db = open()
        val entry = MbidEntry("rec", "art", "Radiohead", Instant.parse("2026-12-19T12:00:00Z"))

        db.mbids.put("isrc:X", entry)
        db.mbids.put("isrc:X", entry.copy(artistName = "Radiohead!"))

        assertEquals(entry.copy(artistName = "Radiohead!"), db.mbids.get("isrc:X"))
        assertNull(db.mbids.get("isrc:Y"))
    }

    @Test
    fun aFailedTransactionLeavesTheTableUntouched() = runBlocking {
        val db = open()
        db.settings.set("kept", "yes")

        val failure = runCatching {
            db.transaction { connection ->
                connection.prepare("INSERT INTO settings (key, value) VALUES ('new', 'x')").use { it.step() }
                throw IllegalStateException("boom")
            }
        }.exceptionOrNull()

        assertEquals("boom", failure?.message)
        assertEquals("", db.settings.get("new"))
        assertEquals("yes", db.settings.get("kept"))
    }

    @Test
    fun pruneDropsPoolSongsPastTheirAgeThenKeepsTheNewestUpToTheCap() = runBlocking {
        val db = open()
        val day = 86_400L
        fun song(id: String) = PoolTrack(uri = "spotify:track:$id", name = id, artist = "A", vectorKey = "deezer:$id")
        db.pool.upsert(listOf(song("old")), Instant.ofEpochSecond(10 * day))
        db.pool.upsert(listOf(song("a"), song("b")), Instant.ofEpochSecond(40 * day))
        db.pool.upsert(listOf(song("c"), song("d")), Instant.ofEpochSecond(41 * day))
        db.pool.upsert(listOf(song("a")), Instant.ofEpochSecond(42 * day))

        val removed = db.pool.prune(Instant.ofEpochSecond(11 * day), 3)

        assertEquals(2L, removed)
        assertEquals(setOf("spotify:track:a", "spotify:track:c", "spotify:track:d"), db.pool.all().map { it.uri }.toSet())
        assertEquals(0L, db.pool.prune(Instant.ofEpochSecond(11 * day), 3))
    }

    @Test
    fun aFailedRollbackKeepsTheOriginalErrorAndAttachesTheRollbackOne() = runBlocking {
        val db = open()
        val original = IllegalStateException("insert failed")

        val error = runCatching {
            db.transaction { connection ->
                connection.execSQL("ROLLBACK")
                throw original
            }
        }.exceptionOrNull()

        assertTrue("$error", error != null && Failures.chain(error).any { it === original })
        assertEquals("insert failed", error!!.message)
        assertEquals(1, original.suppressed.size)
        db.settings.set(SettingKeys.LAST_ERROR, "still usable")
        assertEquals("still usable", db.settings.get(SettingKeys.LAST_ERROR))
    }

    private companion object {
        const val DIMENSION = 3
    }
}
