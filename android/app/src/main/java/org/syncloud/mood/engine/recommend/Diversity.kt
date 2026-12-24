package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.textkey.TextKey

object Diversity {

    fun limitPerArtist(candidates: List<Candidate>, perArtist: Int): List<Candidate> {
        val counts = HashMap<String, Int>()
        val out = ArrayList<Candidate>(candidates.size)
        for (c in candidates) {
            val key = TextKey.artist(c.artist)
            val count = counts[key] ?: 0
            if (count >= perArtist) continue
            counts[key] = count + 1
            out += c
        }
        return out
    }
}
