package org.syncloud.mood.player

data class PlayerUiState(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    val updatedAtMs: Long = 0,
    val paused: Boolean = true,
    val liked: Boolean? = null,
    val imageUri: String = "",
    val shuffling: Boolean = false,
    val contextUri: String = "",
    val contextTitle: String = "",
) {
    val isTrack: Boolean
        get() = uri.startsWith("spotify:track:")

    fun positionAt(nowMs: Long): Long {
        val elapsed = if (paused) 0L else (nowMs - updatedAtMs).coerceAtLeast(0L)
        val position = positionMs + elapsed
        return if (durationMs > 0) position.coerceIn(0L, durationMs) else position
    }
}
