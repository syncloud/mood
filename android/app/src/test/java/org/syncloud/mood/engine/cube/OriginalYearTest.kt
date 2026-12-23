package org.syncloud.mood.engine.cube

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.CubeFixtures.NOW
import org.syncloud.mood.engine.cube.CubeFixtures.recording
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.log.SilentLog
import java.io.IOException

class OriginalYearTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun takesTheEarliestMatchingRecording() {
        val byIsrc = listOf(recording("The Kids Aren’t Alright", "The Offspring", "2000-11-13"))
        val found = listOf(
            recording("The Kids Aren’t Alright", "The Offspring", "1998-11-17"),
            recording("The Kids Aren't Alright (live)", "The Offspring", "1999"),
            recording("The Kids Aren't Alright", "Tribute Band", "1990"),
            recording("Self Esteem", "The Offspring", "1994"),
            recording("The Kids Aren't Alright", "The Offspring", ""),
        )
        assertEquals(1998, OriginalYear.of(byIsrc, found, "The Offspring", "The Kids Aren't Alright"))
        assertEquals("isrc only", 2000, OriginalYear.of(byIsrc, emptyList(), "The Offspring", "The Kids Aren't Alright"))
        assertEquals("nothing known", 0, OriginalYear.of(emptyList(), emptyList(), "X", "Y"))
    }

    @Test
    fun enrichPrefersTheOriginalReleaseYear() = runBlocking {
        val db = CubeFixtures.open(folder)
        try {
            val fake = FakeDeezer()
            fake.byIsrc["USSM20100649"] = Track(id = 1, title = "The Kids Aren't Alright", rank = 800000, releaseDate = "2016-01-01", artist = Artist(name = "The Offspring"))
            val mb = FakeMusicBrainz(
                byIsrc = mapOf("USSM20100649" to listOf(recording("The Kids Aren’t Alright", "The Offspring", "2000-11-13"))),
                search = mapOf("The Offspring|The Kids Aren't Alright" to listOf(recording("The Kids Aren’t Alright", "The Offspring", "1998-11-17"))),
            )
            val enricher = Enricher(fake, mb, db.songMeta, { NOW }, SilentLog)
            val songs = listOf(
                SongRef("spotify:track:kids", "The Kids Aren't Alright", "The Offspring", "USSM20100649"),
                SongRef("spotify:track:unknown", "Rare", "Nobody"),
            )

            enricher.enrich(songs, mutableMapOf(), 10)

            val all = db.songMeta.all()
            assertEquals(1998, all.getValue("spotify:track:kids").year)
            assertEquals(800000, all.getValue("spotify:track:kids").rank)
            assertEquals(0L, all.getValue("spotify:track:unknown").deezerId)
            assertEquals(0, all.getValue("spotify:track:unknown").year)
            mb.error = IOException("musicbrainz busy")
            val failing = Enricher(fake, mb, db.songMeta, { NOW }, SilentLog)
            val outcome = failing.enrich(listOf(SongRef("spotify:track:new", "New", "Band", "X")), mutableMapOf(), 10)
            assertNull("a musicbrainz failure must leave the song for the next pass", outcome.error)
            assertEquals(0, outcome.done)
            assertEquals(2, db.songMeta.all().size)
        } finally {
            db.close()
        }
    }
}
