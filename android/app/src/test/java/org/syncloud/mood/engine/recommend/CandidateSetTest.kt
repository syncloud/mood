package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track

class CandidateSetTest {

    @Test
    fun mergesVotes() {
        val set = CandidateSet()
        set.add("Pixies", "Where Is My Mind?", "m1", Via.LISTENBRAINZ, "seed a", 1.0)
        set.add("PIXIES", "Where Is My Mind", "", Via.DEEZER_ARTIST, "seed b", 0.5)
        set.add("Blur", "Song 2", "", Via.LISTENBRAINZ, "seed a", 1.2)
        assertNull(set.add("", "Nothing", "", Via.LISTENBRAINZ, "seed a", 9.0))

        val ranked = set.ranked()

        assertEquals(2, ranked.size)
        val first = ranked[0]
        assertEquals("Pixies", first.artist)
        assertEquals(1.5, first.votes, 0.0)
        assertEquals(2, first.seeds.size)
        assertEquals("m1", first.recordingMbid)
        assertEquals(Via.LISTENBRAINZ, first.via)
    }

    @Test
    fun keepsDeezerData() {
        val set = CandidateSet()
        set.add("Muse", "Hysteria", "", Via.LISTENBRAINZ, "x", 1.0)

        val c = set.addDeezer(Track(id = 6, title = "Hysteria", isrc = "M1", artist = Artist(name = "Muse")), Via.DEEZER_ARTIST, "y", 1.0)!!

        assertTrue(c.hasDeezer)
        assertEquals("M1", c.isrc())
        assertEquals(2.0, c.votes, 0.0)
    }
}
