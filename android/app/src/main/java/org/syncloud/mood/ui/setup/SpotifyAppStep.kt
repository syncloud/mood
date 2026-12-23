package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.syncloud.mood.player.ConnectionState
import org.syncloud.mood.player.ConnectionStatus
import org.syncloud.mood.setup.AppConnectionDiagnosis
import org.syncloud.mood.setup.SetupStep

@Composable
fun SpotifyAppStep(connection: ConnectionStatus, onConnect: () -> Unit, onSkip: () -> Unit, onGo: (SetupStep) -> Unit) {
    StepTitle("Connect the Spotify app")
    val connect = Modifier.testTag("setup-connect")
    when {
        connection.state == ConnectionState.CONNECTED -> StepSuccess("Connected to the Spotify app")
        connection.state == ConnectionState.CONNECTING -> {
            StepNote(connection.label)
            PrimaryButton("Connect", onConnect, enabled = false, modifier = connect)
        }
        connection.state == ConnectionState.FAILED && connection.needsUser -> {
            PrimaryButton("Try again", onConnect, modifier = connect)
            connection.problem?.let { AdviceCard(AppConnectionDiagnosis.of(it), onGo) }
        }
        connection.state == ConnectionState.FAILED -> {
            StepNote(connection.label)
            PrimaryButton("Connect", onConnect, modifier = connect)
        }
        else -> PrimaryButton("Connect", onConnect, modifier = connect)
    }
    if (connection.state != ConnectionState.CONNECTED) {
        QuietButton("Skip for now", onSkip)
        MoreInfo("Why?") {
            StepNote("Music plays and is controlled through the Spotify app on this phone. Without the connection music still starts, but the player strip, likes and skips stay off. You can connect later from the main screen.")
        }
    }
}
