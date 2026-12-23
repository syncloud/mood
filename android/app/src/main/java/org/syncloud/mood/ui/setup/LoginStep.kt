package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.syncloud.mood.setup.SetupAdvice
import org.syncloud.mood.setup.SetupStep

@Composable
fun LoginStep(loggedIn: Boolean, advice: SetupAdvice?, redirectStep: SetupStep, busy: Boolean, onLogIn: () -> Unit, onGo: (SetupStep) -> Unit) {
    StepTitle("Log in to Spotify")
    if (loggedIn) {
        StepSuccess("Logged in to Spotify")
    } else {
        StepText("Use the account that owns the developer app.")
        PrimaryButton("Log in to Spotify", onLogIn, enabled = !busy, modifier = Modifier.testTag("setup-login"))
    }
    if (advice != null) AdviceCard(advice, onGo)
    if (!loggedIn) {
        MoreInfo("Spotify shows an error?") {
            StepNote(
                "Invalid client: the Client ID is wrong, see step ${SetupStep.CLIENT_ID.ordinal + 1}. " +
                    "Invalid redirect URI: the Redirect URIs are missing from your app, see step ${redirectStep.ordinal + 1}."
            )
        }
    }
}
