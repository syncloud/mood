package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class TasteProbe(
    val vector: List<Float> = emptyList(),
    val audio: Double = 0.0,
)
