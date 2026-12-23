package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.deezer.DeezerMatch

class DeezerResolver(private val deezer: DeezerApi) {

    suspend fun resolve(c: Candidate) {
        if (c.hasDeezer) return
        val tracks = deezer.searchTrack(c.artist, c.title, 5)
        val best = DeezerMatch.bestTrack(tracks, c.artist, c.title) ?: return
        c.deezer = best
        c.hasDeezer = true
    }
}
