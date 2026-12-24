package org.syncloud.mood.engine.spotify

import org.syncloud.mood.engine.textkey.TextKey

object TrackMatch {

    fun bestMatch(tracks: List<Track>, title: String, artist: String, durationMs: Int): Track? {
        val wantTitle = TextKey.title(title)
        val wantArtist = TextKey.artist(artist)
        var best: Track? = null
        var bestScore = 0
        for (t in tracks) {
            if (!t.playable() || !hasArtist(t, wantArtist)) continue
            var score = 2
            val got = TextKey.title(t.name)
            when {
                got == wantTitle -> score += 3
                wantTitle != "" && got != "" && (got.contains(wantTitle) || wantTitle.contains(got)) -> score++
                else -> continue
            }
            if (durationMs > 0 && t.durationMs > 0) {
                var diff = t.durationMs - durationMs
                if (diff < 0) diff = -diff
                when {
                    diff <= 3000 -> score += 2
                    diff > 30000 -> score -= 2
                }
            }
            if (score > bestScore) {
                best = t
                bestScore = score
            }
        }
        return if (bestScore > 0) best else null
    }

    fun firstByArtist(tracks: List<Track>, artist: String): Track? {
        val want = TextKey.artist(artist)
        return tracks.firstOrNull { it.playable() && hasArtist(it, want) }
    }

    private fun hasArtist(track: Track, key: String): Boolean = track.artists.any { a ->
        val got = TextKey.artist(a.name)
        got == key || (key != "" && got != "" && (got.contains(key) || key.contains(got)))
    }
}
