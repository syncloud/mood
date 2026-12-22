package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.deezer.Track as DeezerTrack
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.Track

class ExclusionsTest {

    @Test
    fun excludesKnownSongsByUriIsrcAndName() {
        val ex = Exclusions()
        ex.addTrack("spotify:track:a", "isrc1", "Radiohead", "Karma Police")
        val excluded = listOf(
            Candidate(artist = "Radiohead", title = "Karma Police - Remastered"),
            Candidate(artist = "Other", title = "Song", hasDeezer = true, deezer = DeezerTrack(isrc = "ISRC1")),
        )
        for (c in excluded) assertFalse("${c.artist} - ${c.title} should be excluded", ex.allows(c))
        assertTrue("unrelated candidate excluded", ex.allows(Candidate(artist = "Pixies", title = "Where Is My Mind?")))
        assertFalse("uri should be excluded", ex.allowsTrack(Track(uri = "spotify:track:a")))
        assertFalse(
            "an excluded song with a featured artist should be excluded",
            ex.allowsTrack(Track(uri = "spotify:track:z", name = "Karma Police", artists = listOf(Artist(name = "Other"), Artist(name = "Radiohead")))),
        )
    }
}
