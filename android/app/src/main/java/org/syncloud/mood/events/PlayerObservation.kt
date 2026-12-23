package org.syncloud.mood.events

data class PlayerObservation(
    val uri: String,
    val name: String,
    val artist: String,
    val durationMs: Long,
    val positionMs: Long,
    val paused: Boolean,
)
