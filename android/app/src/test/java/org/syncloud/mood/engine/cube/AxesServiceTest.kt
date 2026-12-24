package org.syncloud.mood.engine.cube

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.CubeFixtures.NOW
import org.syncloud.mood.engine.cube.CubeFixtures.near
import org.syncloud.mood.engine.cube.CubeFixtures.putSound
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.SongMeta

class AxesServiceTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun warmEnrichesAndPlaysByNewAxes() = runBlocking {
        val db = CubeFixtures.open(folder)
        try {
            db.library.replace(
                listOf(
                    LibraryTrack(uri = "spotify:track:old", name = "Old", artist = "Classic", isrc = "I-OLD", releaseYear = 1975, addedAt = NOW),
                    LibraryTrack(uri = "spotify:track:mid", name = "Mid", artist = "Nineties", isrc = "I-MID", addedAt = NOW),
                    LibraryTrack(uri = "spotify:track:raw", name = "Raw", artist = "Unplugged", releaseYear = 2012, addedAt = NOW),
                ),
            )
            putSound(db, "spotify:track:old", 0.2f, 0.3f, 0.05f)
            putSound(db, "spotify:track:mid", 0.6f, 0.6f, 0.5f)
            db.pool.upsert(
                listOf(
                    PoolTrack(uri = "spotify:track:synth", name = "Synth", artist = "Robots", isrc = "I-SYN", vectorKey = "deezer:1", releaseYear = 2020),
                    PoolTrack(uri = "spotify:track:ambient", name = "Ambient", artist = "Drones", isrc = "I-AMB", vectorKey = "deezer:2"),
                ),
                NOW,
            )
            putSound(db, "deezer:1", 0.9f, 0.8f, 0.97f)
            putSound(db, "deezer:2", 0.1f, 0.4f, 0.92f)
            val fake = FakeDeezer()
            fake.byIsrc["I-OLD"] = Track(id = 10, rank = 950000, releaseDate = "1971-01-01")
            fake.byIsrc["I-MID"] = Track(id = 11, rank = 400000, releaseDate = "1995-05-05")
            fake.byIsrc["I-SYN"] = Track(id = 12, rank = 1500)
            fake.byIsrc["I-AMB"] = Track(id = 13, rank = 90, releaseDate = "2023-02-02")
            val service = CubeFixtures.service(db, deezer = fake)

            service.warm()

            val byUri = service.snapshot().points.associate { it.uri to it.values }
            assertEquals("points $byUri", 5, byUri.size)
            val raw = byUri.getValue("spotify:track:raw")
            assertNull("a song without a vector has no audio axes: $raw", raw[AxisKeys.ENERGY])
            assertNull("a song deezer could not find has no obscurity: $raw", raw[AxisKeys.OBSCURITY])
            assertEquals(0.0, raw.getValue(AxisKeys.NOVELTY), 0.0)
            assertTrue("deezer's 1971 must win over spotify's 1975", near(byUri.getValue("spotify:track:old").getValue(AxisKeys.ERA), Normalization.eraValue(1971, 2026)))
            assertEquals(1.0, byUri.getValue("spotify:track:ambient").getValue(AxisKeys.OBSCURITY), 0.0)
            assertEquals(0.0, byUri.getValue("spotify:track:old").getValue(AxisKeys.OBSCURITY), 0.0)
            assertTrue(near(byUri.getValue("spotify:track:mid").getValue(AxisKeys.ERA), Normalization.eraValue(1995, 2026)))
            assertTrue(near(raw.getValue(AxisKeys.ERA), Normalization.eraValue(2012, 2026)))
            assertTrue(near(byUri.getValue("spotify:track:synth").getValue(AxisKeys.ERA), Normalization.eraValue(2020, 2026)))
            assertTrue(near(byUri.getValue("spotify:track:ambient").getValue(AxisKeys.ERA), Normalization.eraValue(2023, 2026)))
            val modern = service.snapshot().points.filter { it.modern }.map { it.uri }.toSet()
            assertEquals(setOf("spotify:track:raw", "spotify:track:synth", "spotify:track:ambient"), modern)
            assertEquals(1.0, byUri.getValue("spotify:track:synth").getValue(AxisKeys.ELECTRONIC), 0.0)
            assertEquals(0.0, byUri.getValue("spotify:track:old").getValue(AxisKeys.ELECTRONIC), 0.0)
            assertEquals(0.0, byUri.getValue("spotify:track:old").getValue(AxisKeys.INSTRUMENTAL), 0.0)

            val result = service.play(listOf(Axis(AxisKeys.ELECTRONIC, 1.0), Axis(AxisKeys.INSTRUMENTAL, 1.0)))

            assertEquals(4, result.picks.size)
            assertEquals("spotify:track:synth", result.picks[0].point.uri)
            assertEquals(2, result.exact)
            assertEquals(2, result.relaxed)
            assertFalse("songs without the requested axes must be skipped", result.picks.any { it.point.uri == "spotify:track:raw" })
            val obscure = service.play(listOf(Axis(AxisKeys.OBSCURITY, 1.0)))
            assertEquals("spotify:track:ambient", obscure.picks[0].point.uri)
            assertEquals(4, obscure.picks.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun warmRefetchesOutdatedMetadataOnce() = runBlocking {
        val db = CubeFixtures.open(folder)
        try {
            db.library.replace(listOf(LibraryTrack(uri = "spotify:track:se", name = "Self Esteem", artist = "The Offspring", isrc = "I-SE", addedAt = NOW)))
            db.songMeta.put(SongMeta(uri = "spotify:track:se", deezerId = 1, rank = 7848, year = 2022, checkedAt = NOW))
            val fake = FakeDeezer()
            fake.byIsrc["I-SE"] = Track(id = 2, title = "Self Esteem", rank = 852048, releaseDate = "1994-04-08", artist = Artist(name = "The Offspring"))
            val service = CubeFixtures.service(db, deezer = fake)

            service.warm()

            val meta = db.songMeta.all().getValue("spotify:track:se")
            assertEquals(852048, meta.rank)
            assertEquals(1994, meta.year)
            fake.calls.clear()
            service.warm()
            assertEquals("a second warm-up must not refetch", emptyList<String>(), fake.calls)
        } finally {
            db.close()
        }
    }
}
