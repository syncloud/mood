package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.textkey.TextKey

object ArtistMerge {

    fun of(top: List<ArtistRef>, seeds: List<Seed>): List<ArtistRef> {
        val out = top.toMutableList()
        val index = HashMap<String, Int>(out.size)
        for ((i, a) in out.withIndex()) index[TextKey.artist(a.name)] = i
        for (s in seeds) {
            val key = TextKey.artist(s.artist)
            if (key.isEmpty()) continue
            val i = index[key]
            if (i != null) {
                out[i] = out[i].copy(weight = out[i].weight + s.weight)
                continue
            }
            index[key] = out.size
            out += ArtistRef(name = s.artist, weight = s.weight)
        }
        return out
    }
}
