package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ReasonCase(
    val seeds: List<String> = emptyList(),
    val via: String = "",
    val hasVector: Boolean = false,
    val audio: Double = 0.0,
    val label: String = "",
    val reason: String = "",
)
