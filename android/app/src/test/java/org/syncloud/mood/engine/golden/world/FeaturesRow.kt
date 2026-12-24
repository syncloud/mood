package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class FeaturesRow(
    val key: String = "",
    val relaxed: Double = 0.0,
    val aggressive: Double = 0.0,
    val happy: Double = 0.0,
    val sad: Double = 0.0,
    val danceability: Double = 0.0,
    val acoustic: Double = 0.0,
    val electronic: Double = 0.0,
    val instrumental: Double = 0.0,
)
