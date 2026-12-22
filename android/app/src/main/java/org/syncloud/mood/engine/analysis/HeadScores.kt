package org.syncloud.mood.engine.analysis

data class HeadScores(
    val relaxed: Double = 0.0,
    val aggressive: Double = 0.0,
    val happy: Double = 0.0,
    val sad: Double = 0.0,
    val danceability: Double = 0.0,
    val acoustic: Double = 0.0,
    val electronic: Double = 0.0,
    val instrumental: Double = 0.0,
)
