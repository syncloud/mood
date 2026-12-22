package org.syncloud.mood.engine.recommend

import kotlin.math.ln1p
import kotlin.math.max

object Score {

    private const val VOTE_WEIGHT = 0.05
    private const val POPULARITY_WEIGHT = 0.1

    fun of(audio: Double, votes: Double, popularity: Double): Double =
        audio + VOTE_WEIGHT * ln1p(max(votes, 0.0)) - POPULARITY_WEIGHT * popularity
}
