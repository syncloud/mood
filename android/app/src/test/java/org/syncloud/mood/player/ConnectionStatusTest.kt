package org.syncloud.mood.player

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionStatusTest {

    @Test
    fun theNotificationStaysCalmWhileReconnecting() {
        listOf(
            CaptionCase("playing shows the artist", ConnectionStatus(ConnectionState.CONNECTED), "Nina Simone", "Nina Simone"),
            CaptionCase("connected without a track says so", ConnectionStatus(ConnectionState.CONNECTED), "", "Connected to the Spotify app"),
            CaptionCase("a quiet reconnect keeps the artist", ConnectionStatus(ConnectionState.FAILED, "lost"), "Nina Simone", "Nina Simone"),
            CaptionCase("a quiet reconnect without a track", ConnectionStatus(ConnectionState.FAILED, "lost"), "", "Reconnecting to the Spotify app…"),
            CaptionCase("connecting keeps the artist", ConnectionStatus(ConnectionState.CONNECTING), "Nina Simone", "Nina Simone"),
            CaptionCase(
                "a problem for the user is spelled out",
                ConnectionStatus(ConnectionState.FAILED, "log in to the Spotify app first", needsUser = true),
                "Nina Simone",
                "Spotify connection failed: log in to the Spotify app first",
            ),
            CaptionCase("not connected says so", ConnectionStatus(), "Nina Simone", "Spotify app not connected"),
        ).forEach { case ->
            assertEquals(case.name, case.expected, case.status.caption(case.artist))
        }
    }
}
