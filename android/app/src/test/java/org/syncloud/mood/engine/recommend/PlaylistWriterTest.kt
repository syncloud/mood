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
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import java.io.File
import java.io.IOException

class PlaylistWriterTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val spotify = FakeSpotify()
    private val log = RecordingLog()
    private val uris = listOf("spotify:track:a", "spotify:track:b")
    private lateinit var db: Database

    @Before
    fun open() {
        db = Database.open(BundledSQLiteDriver(), File(folder.root, "mood.db").path, Dispatchers.IO, World.DIMENSION)
    }

    @After
    fun close() = runBlocking {
        db.close()
    }

    private fun writer(): PlaylistWriter =
        PlaylistWriter(spotify, db.settings, PlaylistTarget("Syncloud Mood", PlaylistWriter.DISCOVER_DESCRIPTION, SettingKeys.PLAYLIST_ID, SettingKeys.PLAYLIST_URI), log)

    private suspend fun storePlaylist(id: String) {
        db.settings.set(SettingKeys.PLAYLIST_ID, id)
        db.settings.set(SettingKeys.PLAYLIST_URI, "spotify:playlist:$id")
    }

    @Test
    fun aFirstWriteCreatesThePlaylistAndRemembersIt() = runBlocking {
        val uri = writer().write(uris)

        assertEquals("spotify:playlist:pl1", uri)
        assertEquals(listOf("Syncloud Mood"), spotify.created)
        assertEquals(uris, spotify.replaced["pl1"])
        assertEquals("pl1", db.settings.get(SettingKeys.PLAYLIST_ID))
        assertEquals("spotify:playlist:pl1", db.settings.get(SettingKeys.PLAYLIST_URI))
    }

    @Test
    fun aPlaylistWithTheSameNameIsAdoptedInsteadOfCreatingAnother() = runBlocking {
        spotify.playlists += Playlist(id = "mine", uri = "spotify:playlist:mine", name = "Syncloud Mood")

        val uri = writer().write(uris)

        assertEquals("spotify:playlist:mine", uri)
        assertTrue(spotify.created.isEmpty())
        assertEquals(uris, spotify.replaced["mine"])
    }

    @Test
    fun aStoredPlaylistIsRewrittenInPlace() = runBlocking {
        storePlaylist("kept")

        writer().write(uris)

        assertTrue(spotify.created.isEmpty())
        assertEquals(uris, spotify.replaced["kept"])
    }

    @Test
    fun aFailedFollowCheckKeepsTheStoredPlaylist() = runBlocking {
        storePlaylist("kept")
        spotify.followFailure = IOException("timeout")

        writer().write(uris)

        assertEquals(uris, spotify.replaced["kept"])
        assertTrue(log.at(RecordingLog.WARN).any { it.message == "cannot check playlist follow state" })
    }

    @Test
    fun aPlaylistTheUserRemovedIsReplacedByANewOne() = runBlocking {
        storePlaylist("removed")
        spotify.followed = false

        writer().write(uris)

        assertEquals(listOf("Syncloud Mood"), spotify.created)
        assertEquals(uris, spotify.replaced["pl1"])
        assertEquals("pl1", db.settings.get(SettingKeys.PLAYLIST_ID))
    }

    @Test
    fun aMissingOrForbiddenPlaylistIsRecreatedAndRemembered() = runBlocking {
        for (status in listOf(404, 403)) {
            spotify.created.clear()
            spotify.replaced.clear()
            storePlaylist("gone")
            spotify.replaceFailures += SpotifyApiException(status, "gone", "", "/playlists/gone/items")

            val uri = writer().write(uris)

            assertEquals("status $status", "spotify:playlist:pl1", uri)
            assertEquals("status $status", listOf("Syncloud Mood"), spotify.created)
            assertEquals("status $status", uris, spotify.replaced["pl1"])
            assertEquals("status $status", "pl1", db.settings.get(SettingKeys.PLAYLIST_ID))
            assertEquals("status $status", "spotify:playlist:pl1", db.settings.get(SettingKeys.PLAYLIST_URI))
        }
    }

    @Test
    fun anotherWriteFailureKeepsTheStoredPlaylistAndFails() = runBlocking {
        storePlaylist("kept")
        spotify.replaceFailures += SpotifyApiException(500, "server error", "", "/playlists/kept/items")

        val error = runCatching { writer().write(uris) }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 500))
        assertTrue(spotify.created.isEmpty())
        assertEquals("kept", db.settings.get(SettingKeys.PLAYLIST_ID))
    }
}
