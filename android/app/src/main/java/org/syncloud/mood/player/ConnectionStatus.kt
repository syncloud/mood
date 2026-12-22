package org.syncloud.mood.player

data class ConnectionStatus(
    val state: ConnectionState = ConnectionState.DISCONNECTED,
    val message: String = "",
    val needsUser: Boolean = state == ConnectionState.DISCONNECTED,
    val problem: ConnectionProblem? = null,
) {
    val label: String
        get() = when (state) {
            ConnectionState.DISCONNECTED -> "Spotify app not connected"
            ConnectionState.CONNECTING -> "Connecting to the Spotify app…"
            ConnectionState.CONNECTED -> "Connected to the Spotify app"
            ConnectionState.FAILED -> if (needsUser) "Spotify connection failed: $message" else "Reconnecting to the Spotify app…"
        }

    fun caption(artist: String): String = if (needsUser) label else artist.ifBlank { label }
}
