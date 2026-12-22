package org.syncloud.mood.setup

object SpotifyDashboard {

    const val HOME = "https://developer.spotify.com/dashboard"

    fun appSettings(clientId: String): String = "$HOME/${clientId.trim()}/settings"
}
