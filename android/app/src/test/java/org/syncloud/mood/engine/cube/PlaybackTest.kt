package org.syncloud.mood.engine.cube

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.CubeFixtures.NOW
import org.syncloud.mood.engine.cube.CubeFixtures.energyMoodNovelty
import org.syncloud.mood.engine.cube.CubeFixtures.putVector
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.spotify.Device
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.store.Database
import java.io.IOException

class PlaybackTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val opened = mutableListOf<Database>()

    @After
    fun close() = runBlocking {
        opened.forEach { it.close() }
    }

    @Test
    fun chooseDevice() {
        val phone = Device(id = "phone", name = "Pixel", type = "Smartphone")
        val laptop = Device(id = "laptop", name = "Laptop", type = "Computer")
        val active = Device(id = "speaker", name = "Kitchen", type = "Speaker", isActive = true)
        val restricted = Device(id = "tv", name = "TV", type = "TV", isActive = true, isRestricted = true)
        val noId = Device(name = "Ghost", type = "Smartphone", isActive = true)
        val cases = listOf(
            DeviceChoiceCase(listOf(laptop, phone, active), "speaker"),
            DeviceChoiceCase(listOf(laptop, phone), "phone"),
            DeviceChoiceCase(listOf(Device(id = "p2", type = "smartphone"), laptop), "p2"),
            DeviceChoiceCase(listOf(laptop), "laptop"),
            DeviceChoiceCase(listOf(restricted, noId, laptop), "laptop"),
        )
        for ((i, c) in cases.withIndex()) {
            assertEquals("case $i", c.want, DeviceChoice.choose(c.devices)?.id)
        }
        assertNull("no usable device expected", DeviceChoice.choose(listOf(restricted, noId)))
        assertNull("empty list", DeviceChoice.choose(emptyList()))
    }

    private suspend fun service(player: FakeSpotify, playlist: FakePlaylist): CubeService {
        val db = CubeFixtures.open(folder).also { opened += it }
        db.library.replace(listOf(LibraryTrack(uri = "spotify:track:l1", name = "Liked", artist = "Lib", addedAt = NOW)))
        putVector(db, "spotify:track:l1", 0.5f, 0.5f)
        db.pool.upsert(listOf(PoolTrack(uri = "spotify:track:n1", name = "New", artist = "Fresh", vectorKey = "deezer:1")), NOW)
        putVector(db, "deezer:1", 0.9f, 0.9f)
        return CubeFixtures.service(db, spotify = player, playlist = playlist)
    }

    @Test
    fun playFallsBackWhenNothingCanStart() = runBlocking {
        val cases = listOf(
            PlaybackCase("no devices", FakeSpotify()),
            PlaybackCase("only restricted", FakeSpotify(devices = listOf(Device(id = "tv", type = "TV", isActive = true, isRestricted = true)))),
            PlaybackCase("devices error", FakeSpotify(devicesError = SpotifyApiException(403, "forbidden", "", "/me/player/devices"))),
            PlaybackCase(
                "play error",
                FakeSpotify(
                    devices = listOf(Device(id = "phone", type = "Smartphone")),
                    playError = SpotifyApiException(404, "Player command failed: No active device found", "NO_ACTIVE_DEVICE", "/me/player/play"),
                ),
            ),
        )
        for (c in cases) {
            val playlist = FakePlaylist()
            val result = service(c.player, playlist).play(energyMoodNovelty(1.0, 1.0, 1.0))
            assertFalse(c.name, result.started)
            assertEquals(c.name, "spotify:playlist:now", result.playlistUri)
            assertEquals(c.name, 1, playlist.written.size)
            assertEquals(c.name, 2, result.picks.size)
        }
    }

    @Test
    fun playlistFailureAfterStartIsNotFatal() = runBlocking {
        val journal = mutableListOf<String>()
        val player = FakeSpotify(devices = listOf(Device(id = "phone", type = "Smartphone")), journal = journal)
        val playlist = FakePlaylist(IOException("playlist write failed"), journal)

        val result = service(player, playlist).play(energyMoodNovelty(1.0, 1.0, 1.0))

        assertTrue(result.started)
        assertEquals("", result.playlistUri)
        assertEquals(2, result.picks.size)
        assertEquals(listOf("play", "playlist"), journal)
    }

    @Test
    fun playlistFailureWithoutStartFails() = runBlocking {
        val playlist = FakePlaylist(IOException("playlist write failed"))

        val error = runCatching { service(FakeSpotify(), playlist).play(energyMoodNovelty(1.0, 1.0, 1.0)) }.exceptionOrNull()

        assertTrue("expected an error when nothing plays and the playlist is not written: $error", error?.message.orEmpty().startsWith("write playlist: "))
    }
}
