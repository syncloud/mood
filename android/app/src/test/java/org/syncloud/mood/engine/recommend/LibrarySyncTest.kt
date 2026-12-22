package org.syncloud.mood.engine.recommend

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.store.Database
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import kotlin.math.exp

class LibrarySyncTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val now = Instant.parse("2026-12-17T12:00:00Z")
    private val spotify = FakeSpotify()
    private val log = RecordingLog()
    private lateinit var db: Database

    @Before
    fun open() {
        db = Database.open(BundledSQLiteDriver(), File(folder.root, "mood.db").path, Dispatchers.IO, World.DIMENSION)
    }

    @After
    fun close() = runBlocking {
        db.close()
    }

    private fun sync(): LibrarySync = LibrarySync(spotify, db.library, 5000, { now }, log)

    private fun weights(profile: Profile): Map<String, Double> = profile.seeds.associate { it.uri to it.weight }

    @Test
    fun savedSongsWeighMoreTheMoreRecentlyTheyWereSaved() = runBlocking {
        spotify.saved += SavedTrack(addedAt = now, track = World.spotifyTrack("today", "Today", "A", "I1"))
        spotify.saved += SavedTrack(addedAt = now.minus(Duration.ofDays(365)), track = World.spotifyTrack("year", "Year", "B", "I2"))
        spotify.saved += SavedTrack(addedAt = now.plus(Duration.ofDays(3)), track = World.spotifyTrack("future", "Future", "C", "I3"))

        val profile = sync().sync()

        val seeds = weights(profile)
        assertEquals(1.3, seeds.getValue("spotify:track:today"), 1e-9)
        assertEquals(0.3 + exp(-1.0), seeds.getValue("spotify:track:year"), 1e-9)
        assertEquals("a save dated in the future counts as today", 1.3, seeds.getValue("spotify:track:future"), 1e-9)
        val library = db.library.all().associate { it.uri to it.weight }
        assertEquals(seeds.getValue("spotify:track:year"), library.getValue("spotify:track:year"), 1e-9)
        assertEquals(listOf("spotify:track:today", "spotify:track:future", "spotify:track:year"), profile.seeds.map { it.uri })
    }

    @Test
    fun eachTopRangeAddsItsOwnWeight() = runBlocking {
        spotify.topsByRange["short_term"] = listOf(World.spotifyTrack("short", "Short", "A", ""))
        spotify.topsByRange["medium_term"] = listOf(World.spotifyTrack("medium", "Medium", "B", ""), World.spotifyTrack("short", "Short", "A", ""))
        spotify.topsByRange["long_term"] = listOf(World.spotifyTrack("long", "Long", "C", ""))
        spotify.artistsByRange["short_term"] = listOf(Artist(name = "Radiohead"))
        spotify.artistsByRange["medium_term"] = emptyList()
        spotify.artistsByRange["long_term"] = listOf(Artist(name = "radiohead"), Artist(name = "Muse"))
        spotify.recent = listOf(PlayHistory(track = World.spotifyTrack("long", "Long", "C", ""), playedAt = now))

        val profile = sync().sync()

        val seeds = weights(profile)
        assertEquals(2.5, seeds.getValue("spotify:track:short"), 1e-9)
        assertEquals(1.0, seeds.getValue("spotify:track:medium"), 1e-9)
        assertEquals("long term plus a recent play", 0.8, seeds.getValue("spotify:track:long"), 1e-9)
        assertEquals(listOf("Radiohead", "Muse"), profile.artists.map { it.name })
        assertEquals(2.1, profile.artists[0].weight, 1e-9)
        assertEquals(0.6, profile.artists[1].weight, 1e-9)
        assertTrue("top tracks are seeds, not library songs", db.library.all().isEmpty())
    }

    @Test
    fun aFailingTopRangeOrHistoryLeavesTheRestOfTheProfile() = runBlocking {
        spotify.saved += SavedTrack(addedAt = now, track = World.spotifyTrack("saved", "Saved", "A", "I1"))
        spotify.topsByRange["short_term"] = listOf(World.spotifyTrack("short", "Short", "A", ""))
        spotify.topsByRange["medium_term"] = listOf(World.spotifyTrack("medium", "Medium", "B", ""))
        spotify.topsByRange["long_term"] = listOf(World.spotifyTrack("long", "Long", "C", ""))
        spotify.rangeFailures["medium_term"] = SpotifyApiException(500, "server error", "", "/me/top/tracks")
        spotify.recentFailure = IOException("timeout")

        val profile = sync().sync()

        assertEquals(setOf("spotify:track:saved", "spotify:track:short", "spotify:track:long"), profile.seeds.map { it.uri }.toSet())
        assertTrue(profile.recent.isEmpty())
        assertEquals(listOf("spotify:track:saved"), db.library.all().map { it.uri })
        val warnings = log.at(RecordingLog.WARN).map { it.message }
        assertTrue("$warnings", warnings.containsAll(listOf("top tracks unavailable", "top artists unavailable", "recently played unavailable")))
    }

    @Test
    fun aFailingLibraryFailsTheSyncAndKeepsTheStoredLibrary() = runBlocking {
        spotify.saved += SavedTrack(addedAt = now, track = World.spotifyTrack("saved", "Saved", "A", "I1"))
        sync().sync()
        spotify.savedFailure = IOException("timeout")

        val error = runCatching { sync().sync() }.exceptionOrNull()

        assertTrue("$error", error is IOException)
        assertEquals(listOf("spotify:track:saved"), db.library.all().map { it.uri })
    }
}
