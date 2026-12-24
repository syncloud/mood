package org.syncloud.mood.engine.recommend

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.storage.Housekeeping
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import java.io.File
import java.time.Duration
import java.time.Instant

class RecommenderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: Database
    private lateinit var scope: CoroutineScope
    private lateinit var w: World

    @Before
    fun open() {
        db = Database.open(BundledSQLiteDriver(), File(folder.newFolder(), "mood.db").path, Dispatchers.IO, World.DIMENSION)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        w = World(db, scope)
    }

    @After
    fun close() = runBlocking {
        scope.cancel()
        db.close()
    }

    @Test
    fun runBuildsPlaylistFromSimilarMusic() = runBlocking {
        w.seedRadioheadScenario()

        w.engine.runOrWait()

        assertEquals(listOf("Syncloud Mood"), w.spotify.created)
        val uris = w.spotify.replaced.getValue("pl1")
        for (banned in listOf("spotify:track:karma", "spotify:track:surprises", "spotify:track:creep")) {
            assertFalse("playlist contains excluded $banned: $uris", banned in uris)
        }
        for (want in listOf("spotify:track:mind", "spotify:track:man", "spotify:track:hysteria", "spotify:track:song2")) {
            assertTrue("playlist misses $want: $uris", want in uris)
        }
        assertTrue("Pixies should rank above Blur by sound: $uris", uris.indexOf("spotify:track:mind") < uris.indexOf("spotify:track:song2"))
        val recs = w.db.recommendations.all()
        assertEquals(uris.size, recs.size)
        for (r in recs) {
            assertTrue("reason ${r.reason}", r.reason.contains("Similar to") && r.reason.contains("like your taste"))
        }
        assertEquals("", w.db.settings.get(SettingKeys.LAST_ERROR))
    }

    @Test
    fun secondRunDoesNotRepeatRecommendations() = runBlocking {
        w.seedRadioheadScenario()
        w.engine.runOrWait()
        val first = w.spotify.replaced.getValue("pl1")
        w.now = w.now.plus(Duration.ofHours(24))

        val error = runCatching { w.engine.runOrWait() }.exceptionOrNull()

        assertTrue("expected an exhausted catalogue, got $error (first run $first)", error?.message.orEmpty().contains("no recommendations"))
        assertEquals("no recommendations found", w.db.settings.get(SettingKeys.LAST_ERROR))
    }

    @Test
    fun dislikesAreRespected() = runBlocking {
        w.seedRadioheadScenario()
        w.db.events.add(listOf(Event(uri = "spotify:track:song2", name = "Song 2", artist = "Blur", kind = EventKinds.DISLIKE, at = w.now)))

        w.engine.runOrWait()

        val uris = w.spotify.replaced.getValue("pl1")
        assertFalse("disliked track recommended: $uris", "spotify:track:song2" in uris)
    }

    @Test
    fun runReusesExistingPlaylist() = runBlocking {
        w.seedRadioheadScenario()
        w.db.settings.set(SettingKeys.PLAYLIST_ID, "existing")
        w.db.settings.set(SettingKeys.PLAYLIST_URI, "spotify:playlist:existing")

        w.engine.runOrWait()

        assertEquals(emptyList<String>(), w.spotify.created)
        assertTrue(w.spotify.replaced["existing"].orEmpty().isNotEmpty())
    }

    @Test
    fun runRecreatesUnfollowedPlaylist() = runBlocking {
        w.seedRadioheadScenario()
        w.spotify.followed = false
        w.db.settings.set(SettingKeys.PLAYLIST_ID, "old")
        w.db.settings.set(SettingKeys.PLAYLIST_URI, "spotify:playlist:old")

        w.engine.runOrWait()

        assertEquals(1, w.spotify.created.size)
        assertEquals("spotify:playlist:pl1", w.db.settings.get(SettingKeys.PLAYLIST_URI))
    }

    @Test
    fun musicBrainzLookupsAreCached() = runBlocking {
        w.seedRadioheadScenario()
        w.engine.runOrWait()
        val calls = w.musicBrainz.calls
        w.now = w.now.plus(Duration.ofHours(1))

        runCatching { w.engine.runOrWait() }

        assertEquals(calls, w.musicBrainz.calls)
    }

    @Test
    fun startRefusesWhileRunning() = runBlocking {
        w.seedRadioheadScenario()
        val gate = CompletableDeferred<Unit>()
        w.spotify.gate = gate

        assertTrue(w.engine.start())
        assertFalse("start should refuse while running", w.engine.start())
        assertTrue(w.engine.isRunning())

        gate.complete(Unit)
        withTimeout(5000) { w.engine.running.first { !it } }
        assertFalse(w.engine.isRunning())
    }

    @Test
    fun runOrWaitJoinsTheRunInFlight() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val failure = IllegalStateException("run failed")
        w.spotify.gate = gate
        w.spotify.savedFailure = failure
        assertTrue(w.engine.start())

        val joined = async { runCatching { w.engine.runOrWait() }.exceptionOrNull() }
        val waited = async { runCatching { w.engine.runOrWait() }.exceptionOrNull() }
        delay(50)
        assertFalse("returned before the run finished", joined.isCompleted)

        gate.complete(Unit)
        val error = joined.await()
        val other = waited.await()
        assertNotNull(error)
        assertNotNull(other)
        assertTrue("joined $error", Failures.chain(error!!).any { it === failure })
        assertTrue("waited $other", Failures.chain(other!!).any { it === failure })
        assertEquals("read spotify library: run failed", error.message)
        assertEquals("read spotify library: run failed", other.message)
        assertFalse("still running", w.engine.isRunning())
    }

    @Test
    fun runOrWaitRunsWhenIdle() = runBlocking {
        w.seedRadioheadScenario()

        w.engine.runOrWait()

        assertTrue("no playlist written", w.spotify.replaced["pl1"].orEmpty().isNotEmpty())
    }

    @Test
    fun activityReportsAnalysisAndEndsIdle() = runBlocking {
        w.seedRadioheadScenario()
        val seen = mutableListOf<Activity>()
        w.embedder.onEmbed = { synchronized(seen) { seen += w.engine.activity.value } }

        w.engine.runOrWait()

        assertTrue("embedder never called", seen.isNotEmpty())
        for (a in seen) {
            assertTrue("activity during analysis $a", a.total > 0 && a.done < a.total)
        }
        assertEquals(listOf(Phase.TASTE, Phase.ANALYSIS), seen.map { it.phase }.distinct())
        assertEquals(Activity(), w.engine.activity.value)
    }

    @Test
    fun onlyASuccessfulRunCountsAsDone() = runBlocking {
        w.seedRadioheadScenario()
        w.spotify.savedFailure = IllegalStateException("library unavailable")
        assertFalse(w.engine.completed.value)

        runCatching { w.engine.runOrWait() }

        assertFalse(w.engine.completed.value)
        w.spotify.savedFailure = null

        w.engine.runOrWait()

        assertTrue(w.engine.completed.value)
    }

    @Test
    fun aStoredRunIsRememberedAsDone() {
        w.engine.rememberCompleted(false)
        assertFalse(w.engine.completed.value)

        w.engine.rememberCompleted(true)
        w.engine.rememberCompleted(false)

        assertTrue(w.engine.completed.value)
    }

    @Test
    fun aCancelledRunKeepsThePreviousErrorInsteadOfRecordingOne() = runBlocking {
        w.seedRadioheadScenario()
        w.db.settings.set(SettingKeys.LAST_ERROR, "write playlist: spotify is down")
        w.engine.rememberLastError("write playlist: spotify is down")
        w.spotify.gate = CompletableDeferred()

        assertTrue(w.engine.start())
        scope.cancel()
        withTimeout(5000) { w.engine.running.first { !it } }

        assertEquals("write playlist: spotify is down", w.db.settings.get(SettingKeys.LAST_ERROR))
        assertEquals("write playlist: spotify is down", w.engine.lastError.value)
        assertTrue(w.log.at(RecordingLog.ERROR).isEmpty())
        assertTrue(w.log.at(RecordingLog.INFO).any { it.message == "recommendation run cancelled" })
    }

    @Test
    fun aFailedRunLogsTheErrorItself() = runBlocking {
        val failure = IllegalStateException("library unavailable")
        w.spotify.savedFailure = failure

        runCatching { w.engine.runOrWait() }

        val logged = w.log.at(RecordingLog.ERROR).single { it.message == "recommendation run failed" }
        assertTrue("${logged.error}", logged.error != null && Failures.chain(logged.error!!).any { it === failure })
    }

    @Test
    fun aRejectedSpotifyLoginStopsResolvingAtTheFirstCandidate() = runBlocking {
        w.seedRadioheadScenario()
        w.spotify.lookupFailure = SpotifyApiException(401, "The access token expired", "", "/search")

        val error = runCatching { w.engine.runOrWait() }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 401))
        assertEquals(1, w.spotify.searches.size + w.spotify.lookups.size)
        assertTrue(w.spotify.replaced.isEmpty())
        assertEquals(error!!.message, w.db.settings.get(SettingKeys.LAST_ERROR))
    }

    @Test
    fun aServerErrorSkipsTheCandidateAndTriesTheNext() = runBlocking {
        w.seedRadioheadScenario()
        w.spotify.lookupFailure = SpotifyApiException(502, "Bad gateway", "", "/search")

        val error = runCatching { w.engine.runOrWait() }.exceptionOrNull()

        assertEquals("no recommendations found", error?.message)
        assertTrue("only ${w.spotify.searches.size + w.spotify.lookups.size} lookups", w.spotify.searches.size + w.spotify.lookups.size > 1)
        assertTrue(w.log.at(RecordingLog.WARN).any { it.message == "spotify resolution failed" })
    }

    @Test
    fun aRunDropsPoolSongsNoRunHasPickedForAMonth() = runBlocking {
        w.seedRadioheadScenario()
        val stale = PoolTrack(uri = "spotify:track:stale", name = "Stale", artist = "Old Band", vectorKey = "deezer:99")
        val recent = PoolTrack(uri = "spotify:track:recent", name = "Recent", artist = "New Band", vectorKey = "deezer:98")
        w.db.pool.upsert(listOf(stale), w.now.minus(Duration.ofDays(31)))
        w.db.pool.upsert(listOf(recent), w.now.minus(Duration.ofDays(29)))

        w.engine.runOrWait()

        val uris = w.db.pool.all().map { it.uri }
        assertFalse("stale pool song kept: $uris", "spotify:track:stale" in uris)
        assertTrue("recent pool song dropped: $uris", "spotify:track:recent" in uris)
        assertTrue("run added nothing: $uris", "spotify:track:mind" in uris)
    }

    @Test
    fun aRunCleansUpStorageAfterItsPoolIsStored() = runBlocking {
        w.seedRadioheadScenario()
        w.db.events.add(listOf(Event("spotify:track:old", "Old", "Gone Band", EventKinds.PLAY, 0, 0, w.now.minus(Duration.ofDays(400)))))
        w.db.vectors.markFailed("deezer:404", "no preview", w.now.minus(Duration.ofDays(400)))

        w.engine.runOrWait()

        assertTrue(w.db.events.all().none { it.uri == "spotify:track:old" })
        assertFalse(w.db.vectors.failedSince("deezer:404", Instant.EPOCH))
        assertEquals(Housekeeping.VECTORS_FLOAT16, w.db.settings.get(SettingKeys.VECTOR_FORMAT))
        assertEquals(Housekeeping.LAYOUT, w.db.settings.get(SettingKeys.DATABASE_LAYOUT))
        assertEquals(w.db.vectors.count(), w.meter.stats.value?.songs)
        val steps = setOf("pool updated", "storage pruned", "storage compacted", "recommendation run finished")
        assertEquals(steps.toList(), w.log.at(RecordingLog.INFO).map { it.message }.filter { it in steps })
    }

    @Test
    fun aFailedCleanupFailsTheRunAndSaysSo() = runBlocking {
        w.seedRadioheadScenario()
        db.read { it.execSQL("ALTER TABLE vector_failures RENAME COLUMN failed_at TO lost_at") }

        val error = runCatching { w.engine.runOrWait() }.exceptionOrNull()

        assertTrue("${error?.message}", error?.message.orEmpty().startsWith("clean up storage: "))
        assertEquals(error!!.message, w.db.settings.get(SettingKeys.LAST_ERROR))
        assertTrue("the playlist was written before the cleanup", w.spotify.replaced.getValue("pl1").isNotEmpty())
    }
}
