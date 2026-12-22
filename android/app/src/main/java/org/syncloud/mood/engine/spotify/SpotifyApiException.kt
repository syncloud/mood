package org.syncloud.mood.engine.spotify

class SpotifyApiException(
    val status: Int,
    val apiMessage: String,
    val reason: String,
    val path: String,
) : Exception(
    if (reason.isNotEmpty()) "spotify $path: HTTP $status $apiMessage ($reason)" else "spotify $path: HTTP $status $apiMessage",
) {

    companion object {
        fun isStatus(error: Throwable, status: Int): Boolean {
            var current: Throwable? = error
            while (current != null) {
                if (current is SpotifyApiException) return current.status == status
                current = current.cause
            }
            return false
        }
    }
}
