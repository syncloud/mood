package org.syncloud.mood.ui

object RunFailure {

    fun text(error: String): String {
        val text = error.lowercase()
        return when {
            NETWORK.any { it in text } -> "The phone couldn't reach the internet."
            "http 429" in text -> "Spotify asked for a pause after too many requests."
            "premium" in text -> "Spotify needs a Premium account for this."
            "registered" in text || "http 403" in text -> "Spotify refused this account. Log in as the owner of your Spotify app, or add this account under User Management."
            "http 401" in text || "log in again" in text || "not connected" in text -> "Spotify didn't accept the login."
            "no recommendations found" in text -> "No new songs turned up. They are found through your liked songs, so like a few more on Spotify."
            text.startsWith("read spotify library") -> "Your liked songs couldn't be read from Spotify."
            text.startsWith("write playlist") -> "The Syncloud Mood playlist couldn't be saved on Spotify."
            text.startsWith("clean up storage") -> "Storage on this phone couldn't be tidied up."
            "deezer" in text -> "Deezer, where the previews come from, didn't answer."
            "listenbrainz" in text || "musicbrainz" in text -> "ListenBrainz or MusicBrainz, where similar songs come from, didn't answer."
            else -> "Something went wrong."
        }
    }

    private val NETWORK = listOf(
        "unable to resolve host",
        "unknownhost",
        "failed to connect",
        "connectexception",
        "timeout",
        "timed out",
        "network is unreachable",
        "connection reset",
        "connection abort",
    )
}
