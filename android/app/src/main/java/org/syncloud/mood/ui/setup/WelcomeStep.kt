package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable

@Composable
fun WelcomeStep(onCopyAll: () -> Unit) {
    StepTitle("Welcome to Syncloud Mood")
    StepText("Connect the app to your own Spotify developer app. Needs Spotify Premium and about 5 minutes.")
    SecondaryButton("Copy all steps", onCopyAll)
    MoreInfo("How it works") {
        StepNote("Syncloud Mood learns from the songs you like on Spotify and plays new ones that fit the mood you pick. It runs on this phone and talks directly to Spotify, Deezer, MusicBrainz and ListenBrainz. There is no server and no account with us.")
        StepNote("Spotify only lets apps in through a developer app that you own, so you create one and are its only user.")
        StepNote("Copy all steps gives the whole setup as text, to follow on a computer or to give to an AI assistant.")
    }
}
