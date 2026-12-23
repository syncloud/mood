package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class MaxCosineCase(
    val vector: List<Float> = emptyList(),
    val set: List<List<Float>> = emptyList(),
    val value: Double = 0.0,
)
