package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class NormalizeCase(
    val input: List<Float> = emptyList(),
    val output: List<Float> = emptyList(),
)
