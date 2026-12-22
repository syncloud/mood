package org.syncloud.mood.engine.recommend

import kotlin.math.min

object Popularity {

    fun of(c: Candidate): Double =
        if (c.hasDeezer && c.deezer.rank > 0) min(1.0, c.deezer.rank.toDouble() / 1e6) else 0.5
}
