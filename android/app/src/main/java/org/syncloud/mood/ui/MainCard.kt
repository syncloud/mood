package org.syncloud.mood.ui

import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus
import org.syncloud.mood.player.ConnectionStatus

enum class MainCard {
    ENGINE_FAILED,
    LOGIN,
    CONNECT,
    NONE;

    companion object {
        fun of(host: HostStatus, spotifyLoggedIn: Boolean?, connection: ConnectionStatus): MainCard = when {
            host.stage == HostStage.FAILED -> ENGINE_FAILED
            spotifyLoggedIn == false -> LOGIN
            connection.needsUser -> CONNECT
            else -> NONE
        }
    }
}
