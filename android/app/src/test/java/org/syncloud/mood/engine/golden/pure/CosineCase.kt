package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class CosineCase(
    val a: List<Float> = emptyList(),
    val b: List<Float> = emptyList(),
    val value: Double = 0.0,
)
