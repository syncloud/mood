package org.syncloud.mood.events

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.ListenEvent

@Serializable
data class Event(
    val uri: String,
    val name: String,
    val artist: String,
    val kind: EventKind,
    @SerialName("position_ms") val positionMs: Long,
    @SerialName("duration_ms") val durationMs: Long,
    val at: String,
) {
    fun listenEvent(): ListenEvent = ListenEvent(uri, name, artist, kind.key, positionMs, durationMs, at)
}
