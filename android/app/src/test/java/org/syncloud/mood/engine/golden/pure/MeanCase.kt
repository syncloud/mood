package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class MeanCase(
    val points: List<List<Float>> = emptyList(),
    val output: List<Float> = emptyList(),
)
