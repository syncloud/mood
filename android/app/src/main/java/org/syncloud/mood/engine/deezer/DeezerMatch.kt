package org.syncloud.mood.engine.deezer

import org.syncloud.mood.engine.textkey.TextKey

object DeezerMatch {

    fun bestTrack(tracks: List<Track>, artist: String, title: String): Track? {
        val wantArtist = TextKey.artist(artist)
        val wantTitle = TextKey.title(title)
        var best: Track? = null
        var bestScore = 0
        for (t in tracks) {
            if (!sameArtist(TextKey.artist(t.artist.name), wantArtist)) continue
            val gotTitle = TextKey.title(t.title)
            var score = when {
                gotTitle == wantTitle -> 3
                wantTitle != "" && gotTitle != "" && (gotTitle.contains(wantTitle) || wantTitle.contains(gotTitle)) -> 1
                else -> continue
            }
            if (t.preview != "") score++
            if (score > bestScore) {
                best = t
                bestScore = score
            }
        }
        return if (bestScore > 0) best else null
    }

    fun versions(tracks: List<Track>, artist: String, title: String): List<Track> {
        val wantArtist = TextKey.artist(artist)
        val wantTitle = TextKey.title(title)
        return tracks.filter { t ->
            sameArtist(TextKey.artist(t.artist.name), wantArtist) && t.id != 0L && TextKey.title(t.title) == wantTitle
        }
    }

    private fun sameArtist(got: String, want: String): Boolean =
        got == want || (want != "" && got != "" && (got.contains(want) || want.contains(got)))
}
