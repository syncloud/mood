package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class KMeansCase(
    val seed1: String = "0",
    val seed2: String = "0",
    val k: Int = 0,
    val iterations: Int = 0,
    val points: List<List<Float>> = emptyList(),
    val centroids: List<List<Float>> = emptyList(),
)
