package org.syncloud.mood.engine.recommend

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.store.Database
import java.io.File

class PoolTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: Database
    private lateinit var scope: CoroutineScope

    @Before
    fun open() {
        db = Database.open(BundledSQLiteDriver(), File(folder.newFolder(), "mood.db").path, Dispatchers.IO, World.DIMENSION)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun close() = runBlocking {
        scope.cancel()
        db.close()
    }

    @Test
    fun runFillsCubePoolBeyondPlaylist() = runBlocking {
        val w = World(db, scope, Options(playlistSize = 2))
        w.seedRadioheadScenario()

        w.engine.runOrWait()

        val playlist = w.spotify.replaced.getValue("pl1")
        assertEquals(2, playlist.size)
        val pool = w.db.pool.all()
        assertTrue("pool ${pool.size} should extend beyond the playlist ${playlist.size}", pool.size > playlist.size)
        for (p in pool) {
            assertTrue("incomplete pool entry $p", p.vectorKey.startsWith("deezer:") && p.name.isNotEmpty() && p.artist.isNotEmpty())
            assertNotNull("pool entry without vector $p", w.db.vectors.get(p.vectorKey))
        }
        val uris = pool.map { it.uri }
        for (uri in playlist) assertTrue("playlist track $uri missing from pool $uris", uri in uris)
        for (excluded in listOf("spotify:track:karma", "spotify:track:surprises", "spotify:track:creep")) {
            assertFalse("pool contains excluded $excluded", excluded in uris)
        }
        for (want in listOf("spotify:track:mind", "spotify:track:man", "spotify:track:hysteria", "spotify:track:song2")) {
            assertTrue("pool misses $want: $uris", want in uris)
        }
    }

    @Test
    fun runFinishedHookRuns() = runBlocking {
        var calls = 0
        val w = World(db, scope, afterRun = { calls++ })
        w.seedRadioheadScenario()

        w.engine.runOrWait()

        assertEquals(1, calls)
    }

    @Test
    fun runKeepsAtMostTheRowCapOfTheNewestPoolSongs() = runBlocking {
        val w = World(db, scope, Options(playlistSize = 2, poolMaxRows = 3))
        w.seedRadioheadScenario()

        w.engine.runOrWait()

        assertEquals(3, w.db.pool.all().size)
    }

    @Test
    fun libraryAndPoolKeepSpotifyReleaseYears() = runBlocking {
        val w = World(db, scope)
        w.seedRadioheadScenario()
        val first = w.spotify.saved[0]
        w.spotify.saved[0] = first.copy(track = first.track.copy(album = first.track.album.copy(releaseDate = "1997-06-17")))
        val mind = w.spotify.catalog.getValue("mind")
        w.spotify.addCatalog(mind.copy(album = mind.album.copy(releaseDate = "1988")))

        w.engine.runOrWait()

        val years = w.db.library.all().associate { it.uri to it.releaseYear }
        assertEquals(1997, years["spotify:track:karma"])
        assertEquals(0, years["spotify:track:surprises"])
        for (p in w.db.pool.all()) {
            if (p.uri == "spotify:track:mind") assertEquals("pool year $p", 1988, p.releaseYear)
        }
    }
}
