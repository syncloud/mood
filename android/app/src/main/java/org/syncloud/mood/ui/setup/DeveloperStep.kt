package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable
import org.syncloud.mood.setup.SpotifyDashboard

@Composable
fun DeveloperStep(onOpenUrl: (String) -> Unit, onReuse: () -> Unit) {
    StepTitle("Open Spotify for Developers")
    StepText("Log in and accept the terms.")
    PrimaryButton("Open the dashboard", { onOpenUrl(SpotifyDashboard.HOME) })
    SecondaryButton("I already have a developer app", onReuse)
    MoreInfo("Why?") {
        StepNote("Spotify allows one developer app per person, and its owner needs Spotify Premium. If you already have one, for example for Home Assistant, reuse it and add the values below to it.")
    }
}
