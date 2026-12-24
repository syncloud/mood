package org.syncloud.mood.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus
import org.syncloud.mood.player.ConnectionState
import org.syncloud.mood.player.ConnectionStatus

class MainCardTest {

    private val ready = HostStatus(HostStage.READY)
    private val connected = ConnectionStatus(ConnectionState.CONNECTED)

    @Test
    fun oneCardAtATime() {
        listOf(
            MainCardCase("an engine that failed to start wins", HostStatus(HostStage.FAILED, "models"), true, connected, MainCard.ENGINE_FAILED),
            MainCardCase("logged out by Spotify asks to log in", ready, false, connected, MainCard.LOGIN),
            MainCardCase("login unknown yet waits for the status", ready, null, connected, MainCard.NONE),
            MainCardCase("never connected asks to connect", ready, true, ConnectionStatus(), MainCard.CONNECT),
            MainCardCase("everything ready shows nothing", ready, true, connected, MainCard.NONE),
        ).forEach { case ->
            assertEquals(case.name, case.expected, MainCard.of(case.host, case.loggedIn, case.connection))
        }
    }

    @Test
    fun onlyAProblemForTheUserShowsTheConnectCard() {
        listOf(
            MainCardCase("connecting on its own stays quiet", ready, true, ConnectionStatus(ConnectionState.CONNECTING), MainCard.NONE),
            MainCardCase("a lost connection being retried stays quiet", ready, true, ConnectionStatus(ConnectionState.FAILED, "lost"), MainCard.NONE),
            MainCardCase("a failure the user must fix asks to connect", ready, true, ConnectionStatus(ConnectionState.FAILED, "log in", needsUser = true), MainCard.CONNECT),
            MainCardCase("missing approval asks to connect", ready, true, ConnectionStatus(ConnectionState.DISCONNECTED, "not approved", needsUser = true), MainCard.CONNECT),
        ).forEach { case ->
            assertEquals(case.name, case.expected, MainCard.of(case.host, case.loggedIn, case.connection))
        }
    }
}
