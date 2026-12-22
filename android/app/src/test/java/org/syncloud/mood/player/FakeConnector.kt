package org.syncloud.mood.player

class FakeConnector(private val clock: () -> Long) : RemoteConnector {

    var installed = true
    var refusal: Throwable? = null
    val attempts = mutableListOf<PendingConnect>()

    override fun isSpotifyInstalled(): Boolean = installed

    override fun connect(clientId: String, connected: (PlayerRemote) -> Unit, failed: (Throwable) -> Unit) {
        attempts += PendingConnect(clientId, clock(), connected, failed)
        refusal?.let(failed)
    }

    fun accept(remote: PlayerRemote) {
        attempts.last().connected(remote)
    }

    fun refuse(error: Throwable) {
        attempts.last().failed(error)
    }
}
