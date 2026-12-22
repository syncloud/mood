package org.syncloud.mood.engine

data class ListenEvent(
    val uri: String,
    val name: String,
    val artist: String,
    val kind: String,
    val positionMs: Long,
    val durationMs: Long,
    val at: String,
)
