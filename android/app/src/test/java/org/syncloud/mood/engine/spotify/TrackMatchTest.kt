package org.syncloud.mood.engine.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackMatchTest {

    private fun track(uri: String, name: String, artist: String, durationMs: Int): Track =
        Track(uri = uri, name = name, type = "track", durationMs = durationMs, artists = listOf(Artist(name = artist)))

    @Test
    fun bestMatchPrefersExactTitleAndDuration() {
        val tracks = listOf(
            track("spotify:track:live", "Karma Police - Live", "Radiohead", 300000),
            track("spotify:track:other", "Karma Police", "Cover Band", 264000),
            track("spotify:track:orig", "Karma Police", "Radiohead", 264000),
            track("spotify:track:remaster", "Karma Police - Remastered", "Radiohead", 200000),
        )

        assertEquals("spotify:track:orig", TrackMatch.bestMatch(tracks, "Karma Police", "Radiohead", 263000)?.uri)
    }

    @Test
    fun bestMatchRejectsWrongArtist() {
        val tracks = listOf(track("spotify:track:x", "Karma Police", "Cover Band", 264000))

        assertNull(TrackMatch.bestMatch(tracks, "Karma Police", "Radiohead", 264000))
    }

    @Test
    fun bestMatchSkipsLocalTracks() {
        val local = track("spotify:local:x", "Song", "Artist", 0).copy(isLocal = true)

        assertNull(TrackMatch.bestMatch(listOf(local), "Song", "Artist", 0))
    }

    @Test
    fun bestMatchAcceptsFeaturedArtistCredit() {
        val track = Track(uri = "spotify:track:f", name = "So What", type = "track", artists = listOf(Artist(name = "John Coltrane"), Artist(name = "Miles Davis")))

        assertEquals("spotify:track:f", TrackMatch.bestMatch(listOf(track), "So What (feat. John Coltrane)", "Miles Davis", 0)?.uri)
    }

    @Test
    fun firstByArtist() {
        val tracks = listOf(track("spotify:track:a", "X", "Other", 0), track("spotify:track:b", "Y", "Radiohead", 0))

        assertEquals("spotify:track:b", TrackMatch.firstByArtist(tracks, "radiohead")?.uri)
    }

    @Test
    fun trackHelpersMirrorTheApiObject() {
        val track = Track(
            uri = "spotify:track:t",
            album = Album(images = listOf(Image("big", 640, 640), Image("mid", 300, 300), Image("small", 64, 64))),
            artists = listOf(Artist(name = "First"), Artist(name = "Second")),
        )

        assertEquals("mid", track.imageUrl())
        assertEquals("First", track.firstArtist())
        assertEquals(true, track.playable())
        assertEquals(false, track.copy(type = "episode").playable())
        assertEquals("", Track().firstArtist())
    }
}
