package org.syncloud.mood.ui

import org.syncloud.mood.host.HostStatus
import org.syncloud.mood.player.ConnectionStatus

data class MainCardCase(
    val name: String,
    val host: HostStatus,
    val loggedIn: Boolean?,
    val connection: ConnectionStatus,
    val expected: MainCard,
)
