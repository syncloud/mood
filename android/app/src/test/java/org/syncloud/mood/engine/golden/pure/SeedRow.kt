package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SeedRow(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val isrc: String = "",
    val durationMs: Int = 0,
    val weight: Double = 0.0,
)
