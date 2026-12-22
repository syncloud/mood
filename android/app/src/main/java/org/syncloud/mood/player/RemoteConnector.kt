package org.syncloud.mood.player

interface RemoteConnector {
    fun isSpotifyInstalled(): Boolean
    fun connect(clientId: String, connected: (PlayerRemote) -> Unit, failed: (Throwable) -> Unit)
}
