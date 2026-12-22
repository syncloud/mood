package org.syncloud.mood.engine.deezer

import org.junit.Assert.assertEquals
import org.junit.Test

class DeezerMatchTest {

    @Test
    fun bestTrackPrefersPreview() {
        val tracks = listOf(
            Track(id = 1, title = "Karma Police", artist = Artist(name = "Radiohead")),
            Track(id = 2, title = "Karma Police", artist = Artist(name = "Radiohead"), preview = "https://p"),
            Track(id = 3, title = "Karma Police", artist = Artist(name = "Someone Else"), preview = "https://p"),
        )

        assertEquals(2L, DeezerMatch.bestTrack(tracks, "Radiohead", "Karma Police (Remastered)")?.id)
    }

    @Test
    fun versionsKeepOnlyTheSameSong() {
        val tracks = listOf(
            Track(id = 1, title = "Self Esteem", rank = 7848, artist = Artist(name = "The Offspring")),
            Track(id = 2, title = "Self Esteem (2008 Remaster)", rank = 852048, artist = Artist(name = "The Offspring")),
            Track(id = 3, title = "Self Esteem", rank = 999999, artist = Artist(name = "Karaoke Hits Band")),
            Track(id = 4, title = "Self Esteem Pt. 2", rank = 500000, artist = Artist(name = "The Offspring")),
            Track(id = 0, title = "Self Esteem", rank = 1, artist = Artist(name = "The Offspring")),
        )

        assertEquals(listOf(1L, 2L), DeezerMatch.versions(tracks, "The Offspring", "Self Esteem").map { it.id })
    }

    @Test
    fun releasedFallsBackToTheAlbumDate() {
        assertEquals("1997-05-28", Track(releaseDate = "1997-05-28", album = Album(releaseDate = "1997-06-17")).released())
        assertEquals("1997-06-17", Track(album = Album(releaseDate = "1997-06-17")).released())
    }
}
