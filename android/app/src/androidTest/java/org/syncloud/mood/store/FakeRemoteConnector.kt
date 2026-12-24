package org.syncloud.mood.store

import android.os.Handler
import org.syncloud.mood.player.PlayerRemote
import org.syncloud.mood.player.RemoteConnector

class FakeRemoteConnector(private val player: FakePlayerRemote, private val main: Handler) : RemoteConnector {

    override fun isSpotifyInstalled(): Boolean = true

    override fun connect(clientId: String, connected: (PlayerRemote) -> Unit, failed: (Throwable) -> Unit) {
        main.post {
            player.open()
            connected(player)
        }
    }
}
