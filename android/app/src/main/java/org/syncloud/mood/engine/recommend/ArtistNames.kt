package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.spotify.Track

object ArtistNames {

    fun of(t: Track): String = t.artists.joinToString(", ") { it.name }
}
