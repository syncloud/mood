package org.syncloud.mood.engine.model

import java.time.Instant

data class Event(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val kind: String = "",
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val at: Instant = Instant.EPOCH,
)
