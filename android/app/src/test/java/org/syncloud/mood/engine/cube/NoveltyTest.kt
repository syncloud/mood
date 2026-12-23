package org.syncloud.mood.engine.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.recommend.Via

class NoveltyTest {

    @Test
    fun levels() {
        val library = listOf(
            LibraryTrack(uri = "spotify:track:w1", name = "1", artist = "Within Temptation"),
            LibraryTrack(uri = "spotify:track:w2", name = "2", artist = "Within Temptation"),
            LibraryTrack(uri = "spotify:track:w3", name = "3", artist = "Within Temptation"),
            LibraryTrack(uri = "spotify:track:n1", name = "Nemo", artist = "Nightwish"),
        )
        val events = listOf(
            Event(uri = "spotify:track:d1", artist = "Delain", kind = EventKinds.COMPLETE),
            Event(uri = "spotify:track:s1", artist = "Slayer", kind = EventKinds.DISLIKE),
            Event(uri = "spotify:track:k1", artist = "Korn", kind = EventKinds.SKIP, positionMs = 4000),
            Event(uri = "spotify:track:m1", artist = "Muse", kind = EventKinds.SKIP, positionMs = 120000),
            Event(uri = "spotify:track:e1", artist = "Epica", kind = EventKinds.SKIP, positionMs = 2000),
            Event(uri = "spotify:track:e2", artist = "Epica", kind = EventKinds.LIKE),
        )
        val n = Novelty(library, events)
        fun expect(uri: String, artist: String, via: String, want: Double) {
            assertEquals("$uri by $artist", want, n.of(uri, artist, via))
        }
        expect("spotify:track:w1", "Within Temptation", "", 0.0)
        expect("spotify:track:n1", "Nightwish", "", 0.0)
        expect("spotify:track:w9", "Within Temptation, Tarja", "", 0.25)
        expect("spotify:track:n9", "Nightwish", "", 0.5)
        expect("spotify:track:d2", "Delain", "", 0.5)
        expect("spotify:track:e3", "Epica", "", 0.5)
        expect("spotify:track:m2", "Muse", "", 1.0)
        expect("spotify:track:l1", "Lacuna Coil", Via.LISTENBRAINZ_ARTIST, 0.75)
        expect("spotify:track:l2", "Lacuna Coil", Via.DEEZER_ARTIST, 0.75)
        expect("spotify:track:x1", "Xandria", Via.LISTENBRAINZ, 1.0)
        assertNull("Slayer should be excluded", n.of("spotify:track:s2", "Slayer", ""))
        assertNull("Korn should be excluded", n.of("spotify:track:k2", "Korn", ""))
    }
}
