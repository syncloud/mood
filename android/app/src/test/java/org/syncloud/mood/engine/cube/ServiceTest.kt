package org.syncloud.mood.engine.cube

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.CubeFixtures.NOW
import org.syncloud.mood.engine.cube.CubeFixtures.energyMoodNovelty
import org.syncloud.mood.engine.cube.CubeFixtures.find
import org.syncloud.mood.engine.cube.CubeFixtures.putVector
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.NotFoundException
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.recommend.Via
import org.syncloud.mood.engine.spotify.Device
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.Track
import java.time.Duration

class ServiceTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun buildsCubeAndPlaysNearestSongs() = runBlocking {
        val db = CubeFixtures.open(folder)
        try {
            db.library.replace(
                listOf(
                    LibraryTrack(uri = "spotify:track:l1", name = "Calm", artist = "Lib A", addedAt = NOW),
                    LibraryTrack(uri = "spotify:track:l2", name = "Party", artist = "Lib B", addedAt = NOW),
                    LibraryTrack(uri = "spotify:track:l3", name = "Middle", artist = "Lib C", addedAt = NOW),
                ),
            )
            putVector(db, "spotify:track:l1", 0.1f, 0.1f)
            putVector(db, "spotify:track:l2", 0.9f, 0.9f)
            putVector(db, "spotify:track:l3", 0.5f, 0.5f)
            db.pool.upsert(
                listOf(
                    PoolTrack(uri = "spotify:track:p1", name = "Euphoria", artist = "New X", vectorKey = "deezer:1", via = Via.LISTENBRAINZ),
                    PoolTrack(uri = "spotify:track:p2", name = "Sunrise", artist = "New Y", vectorKey = "deezer:2", via = Via.LISTENBRAINZ),
                    PoolTrack(uri = "spotify:track:p3", name = "Hated", artist = "Disliked Z", vectorKey = "deezer:3", via = Via.LISTENBRAINZ),
                    PoolTrack(uri = "spotify:track:p4", name = "Played", artist = "Played W", vectorKey = "deezer:4", via = Via.LISTENBRAINZ),
                    PoolTrack(uri = "spotify:track:p5", name = "Recent", artist = "Recent V", vectorKey = "deezer:5", via = Via.LISTENBRAINZ),
                    PoolTrack(uri = "spotify:track:p7", name = "Another", artist = "Lib B", vectorKey = "deezer:7", via = Via.DEEZER_ARTIST),
                    PoolTrack(uri = "spotify:track:p8", name = "Party", artist = "Lib B", vectorKey = "deezer:8", via = Via.DEEZER_ARTIST),
                ),
                NOW,
            )
            putVector(db, "deezer:1", 0.95f, 0.95f)
            putVector(db, "deezer:2", 0.85f, 0.92f)
            putVector(db, "deezer:3", 0.97f, 0.97f)
            putVector(db, "deezer:4", 0.93f, 0.93f)
            putVector(db, "deezer:5", 0.91f, 0.94f)
            putVector(db, "deezer:7", 0.9f, 0.9f)
            putVector(db, "deezer:8", 0.9f, 0.9f)
            db.events.add(
                listOf(
                    Event(uri = "spotify:track:p3", artist = "Disliked Z", kind = EventKinds.DISLIKE, at = NOW.minus(Duration.ofHours(48))),
                    Event(uri = "spotify:track:p4", artist = "Played W", kind = EventKinds.PLAY, at = NOW.minus(Duration.ofHours(1))),
                    Event(uri = "spotify:track:p4", artist = "Played W", kind = EventKinds.COMPLETE, at = NOW.minus(Duration.ofMinutes(50))),
                ),
            )
            val heads = FakeHeads()
            val journal = mutableListOf<String>()
            val playlist = FakePlaylist(journal = journal)
            val player = FakeSpotify(
                history = listOf(PlayHistory(track = Track(uri = "spotify:track:p5"), playedAt = NOW.minus(Duration.ofHours(2)))),
                devices = listOf(Device(id = "tv", name = "TV", type = "TV"), Device(id = "phone", name = "Pixel", type = "Smartphone")),
                journal = journal,
            )
            val service = CubeFixtures.service(db, heads = heads, spotify = player, playlist = playlist)

            val snap = service.snapshot()

            assertEquals(8, snap.points.size)
            for (uri in listOf("spotify:track:p3", "spotify:track:p8")) assertNull("$uri must not be in the cube", find(snap.points, uri))
            service.snapshot()
            assertEquals("snapshot should be cached", 1, heads.calls)
            assertEquals(10, db.features.all().size)

            val result = service.play(energyMoodNovelty(1.0, 1.0, 1.0))

            assertTrue(result.started)
            assertEquals("spotify:playlist:now", result.playlistUri)
            assertEquals(1, playlist.written.size)
            assertEquals("playback must start before the playlist write", listOf("play", "playlist"), journal)
            val uris = playlist.written[0]
            assertEquals("phone", player.device)
            assertEquals(uris, player.played)
            assertEquals(result.picks.size, uris.size)
            assertEquals("order $uris", listOf("spotify:track:p1", "spotify:track:p2"), uris.take(2))
            for (blocked in listOf("spotify:track:p3", "spotify:track:p4", "spotify:track:p5")) {
                assertFalse("$blocked must not be played: $uris", blocked in uris)
            }
            assertEquals(1.0, result.picks[0].point.values.getValue(AxisKeys.NOVELTY), 0.0)
            val p7 = find(snap.points, "spotify:track:p7")
            assertNotNull(p7)
            assertEquals(0.5, p7!!.values.getValue(AxisKeys.NOVELTY), 0.0)
            val p4 = find(snap.points, "spotify:track:p4")
            assertTrue("recently played songs still belong to the cube: $p4", p4 != null && p4.values.getValue(AxisKeys.ENERGY) > 0.5)
        } finally {
            db.close()
        }
    }

    @Test
    fun playWithEmptyPoolIsNotFound() = runBlocking {
        val db = CubeFixtures.open(folder)
        try {
            val service = CubeFixtures.service(db)

            val error = runCatching { service.play(energyMoodNovelty(0.5, 0.5, 0.5)) }.exceptionOrNull()

            assertTrue("err = $error", error is NotFoundException && error.message.orEmpty().contains("no songs"))
        } finally {
            db.close()
        }
    }
}
