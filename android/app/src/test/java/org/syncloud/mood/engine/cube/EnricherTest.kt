package org.syncloud.mood.engine.cube

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.CubeFixtures.NOW
import org.syncloud.mood.engine.deezer.Album
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.store.Database
import java.io.IOException
import java.time.Duration

class EnricherTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val opened = mutableListOf<Database>()

    @After
    fun close() = runBlocking {
        opened.forEach { it.close() }
    }

    private fun db(): Database = CubeFixtures.open(folder).also { opened += it }

    @Test
    fun enrichUsesIsrcThenSearchAndStoresMisses() = runBlocking {
        val fake = FakeDeezer()
        fake.byIsrc["GBAYE9701368"] = Track(id = 1, rank = 898957, releaseDate = "1997-05-28", album = Album(releaseDate = "1997-06-17"))
        fake.search["Daft Punk|One More Time"] = listOf(Track(id = 2, title = "One More Time", rank = 700000, artist = Artist(name = "Daft Punk")))
        fake.tracks[2] = Track(id = 2, rank = 710000, album = Album(releaseDate = "2001-03-12"))
        val db = db()
        val enricher = Enricher(fake, FakeMusicBrainz(), db.songMeta, { NOW }, SilentLog)
        val songs = listOf(
            SongRef("spotify:track:karma", "Karma Police", "Radiohead", "GBAYE9701368"),
            SongRef("spotify:track:omt", "One More Time", "Daft Punk, Romanthony", "NOTONDEEZER"),
            SongRef("spotify:track:ghost", "Ghost", "Nobody"),
        )
        val known = mutableMapOf<String, SongMeta>()

        val outcome = enricher.enrich(songs, known, 10)

        assertEquals(3, outcome.done)
        assertEquals(null, outcome.error)
        val all = db.songMeta.all()
        assertEquals(SongMeta("spotify:track:karma", 1, 898957, 1997, NOW), all["spotify:track:karma"])
        assertEquals("search hit needs the full track for its date", SongMeta("spotify:track:omt", 2, 710000, 2001, NOW), all["spotify:track:omt"])
        assertEquals("a miss must be remembered", SongMeta("spotify:track:ghost", 0, 0, 0, NOW), all["spotify:track:ghost"])
        assertTrue("search must use the first artist only: ${fake.calls}", "search:Daft Punk|One More Time" in fake.calls)
        fake.calls.clear()
        val again = enricher.enrich(songs, known, 10)
        assertEquals("second pass must not call deezer", 0, again.done)
        assertEquals(emptyList<String>(), fake.calls)
    }

    @Test
    fun dueOrdersUncheckedFirstAndRespectsLimit() {
        val enricher = Enricher(FakeDeezer(), FakeMusicBrainz(), db().songMeta, { NOW }, SilentLog)
        val songs = listOf("stale", "fresh", "missing-old", "missing-new", "new1", "new2", "new1").map { SongRef(uri = it) }
        val known = mapOf(
            "stale" to SongMeta(uri = "stale", deezerId = 5, checkedAt = NOW.minus(Duration.ofDays(90))),
            "fresh" to SongMeta(uri = "fresh", deezerId = 6, checkedAt = NOW.minus(Duration.ofDays(1))),
            "missing-old" to SongMeta(uri = "missing-old", checkedAt = NOW.minus(Duration.ofDays(20))),
            "missing-new" to SongMeta(uri = "missing-new", checkedAt = NOW.minus(Duration.ofDays(1))),
        )

        assertEquals(listOf("new1", "new2", "missing-old", "stale"), enricher.due(songs, known, 10).map { it.uri })
        val limited = enricher.due(songs, known, 2)
        assertEquals(2, limited.size)
        assertEquals("new1", limited[0].uri)
    }

    @Test
    fun enrichStopsWhenDeezerKeepsFailing() = runBlocking {
        val fake = FakeDeezer()
        fake.error = IOException("deezer down")
        val db = db()
        val enricher = Enricher(fake, FakeMusicBrainz(), db.songMeta, { NOW }, SilentLog)
        val songs = listOf("a", "b", "c", "d", "e", "f", "g", "h").map { SongRef(uri = it, name = it, artist = "x", isrc = "I$it") }

        val outcome = enricher.enrich(songs, mutableMapOf(), 100)

        assertNotNull(outcome.error)
        assertEquals(0, outcome.done)
        assertEquals(5, fake.calls.size)
        assertEquals("transient failures must not be stored as misses", 0, db.songMeta.all().size)
    }

    @Test
    fun enrichRatesTheSongByItsBestKnownVersion() = runBlocking {
        val fake = FakeDeezer()
        fake.byIsrc["USEP40312208"] = Track(id = 1658438592, title = "Self Esteem", rank = 7848, releaseDate = "2022-01-01", artist = Artist(name = "The Offspring"))
        fake.search["The Offspring|Self Esteem"] = listOf(
            Track(id = 378299601, title = "Self Esteem (2008 Remaster)", rank = 852048, artist = Artist(name = "The Offspring")),
            Track(id = 5, title = "Self Esteem", rank = 990000, artist = Artist(name = "Karaoke Band")),
        )
        fake.tracks[378299601] = Track(id = 378299601, rank = 852048, releaseDate = "1994-04-08")
        val db = db()
        val enricher = Enricher(fake, FakeMusicBrainz(), db.songMeta, { NOW }, SilentLog)

        enricher.enrich(listOf(SongRef("spotify:track:se", "Self Esteem", "The Offspring", "USEP40312208")), mutableMapOf(), 10)

        val m = db.songMeta.all().getValue("spotify:track:se")
        assertEquals("a rare re-release must not make a hit look obscure or new: $m", SongMeta("spotify:track:se", 378299601, 852048, 1994, NOW), m)
    }

    @Test
    fun earliestYear() {
        assertEquals(1994, Years.earliest(2022, 1994, 0))
        assertEquals(0, Years.earliest(0, 0))
        assertEquals(2008, Years.earliest(0, 2008))
    }
}
