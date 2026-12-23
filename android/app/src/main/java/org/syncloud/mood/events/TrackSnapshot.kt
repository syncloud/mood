package org.syncloud.mood.events

data class TrackSnapshot(
    val uri: String,
    val name: String,
    val artist: String,
    val durationMs: Long,
    val positionMs: Long,
    val observedAtMs: Long,
    val paused: Boolean,
    val furthestMs: Long,
    val disliked: Boolean,
) {
    fun positionAt(nowMs: Long): Long {
        val elapsed = if (paused) 0L else (nowMs - observedAtMs).coerceAtLeast(0L)
        val position = positionMs + elapsed
        return if (durationMs > 0) position.coerceAtMost(durationMs) else position
    }

    fun reachedAt(nowMs: Long): Long = maxOf(furthestMs, positionAt(nowMs))
}
