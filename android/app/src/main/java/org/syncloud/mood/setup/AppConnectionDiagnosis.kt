package org.syncloud.mood.setup

import org.syncloud.mood.player.ConnectionProblem

object AppConnectionDiagnosis {

    fun of(problem: ConnectionProblem): SetupAdvice = when (problem) {
        ConnectionProblem.NO_CLIENT_ID -> SetupAdvice("Save your app's Client ID first.", SetupStep.CLIENT_ID)
        ConnectionProblem.NOT_INSTALLED -> SetupAdvice("Install Spotify from Google Play and log in, then try again.")
        ConnectionProblem.NOT_LOGGED_IN -> SetupAdvice("Open the Spotify app and log in, then try again.")
        ConnectionProblem.NOT_APPROVED -> SetupAdvice("Spotify needs your approval. Try again and press Agree.")
        ConnectionProblem.APPROVAL_CANCELLED -> SetupAdvice("Approval closed. Try again and press Agree.")
        ConnectionProblem.APPROVAL_REJECTED -> SetupAdvice(
            "Spotify rejected the app. Check the package name and SHA1 in your app's settings.",
            SetupStep.ANDROID_PACKAGE,
        )
        ConnectionProblem.NO_ANSWER -> SetupAdvice("Spotify didn't answer. Open Spotify once, then try again.")
        ConnectionProblem.LOST -> SetupAdvice("The connection to Spotify dropped. Open Spotify once, then try again.")
    }
}
