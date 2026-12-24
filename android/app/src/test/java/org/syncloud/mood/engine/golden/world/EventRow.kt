package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class EventRow(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val kind: String = "",
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val at: String = "",
)
