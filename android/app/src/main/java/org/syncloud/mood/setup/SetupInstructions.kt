package org.syncloud.mood.setup

import org.syncloud.mood.player.SpotifyApproval
import org.syncloud.mood.settings.SpotifyAppSetup

object SetupInstructions {

    fun text(packageName: String, sha1: String): String = """
        Set up Syncloud Mood with your own Spotify developer app

        Syncloud Mood is a music recommender that runs on your Android phone and talks directly to Spotify. Spotify only lets apps in through a developer app that you own, so you create one and are both its developer and its only user.

        You need: Spotify Premium (Spotify requires it for the owner of a development app), about 5 minutes and a browser.

        Spotify allows one development app per developer. If you already have one (for example for Home Assistant), reuse it: skip step 2 and add the values below to that app.

        1. Open ${SpotifyDashboard.HOME} and log in with your Spotify account. Accept the developer terms and verify your email if Spotify asks.
        2. Press "Create app". Name and description can be anything, for example "Syncloud Mood".
        3. Under "Redirect URIs" add both of these, pressing "Add" after each one:
           ${SpotifyAppSetup.LOGIN_REDIRECT_URI}
           ${SpotifyApproval.REDIRECT_URI}
        4. Under "Which API/SDKs are you planning to use?" tick "Web API" and "Android". Accept the terms and press "Save".
        5. Open the app's settings, press "Edit" and under "Android packages" add:
           Package name: $packageName
           SHA1 fingerprint: $sha1
           Check that both redirect URIs from step 3 are listed, then press "Save".
        6. Copy the app's Client ID (32 characters) and paste it into Syncloud Mood. The Client secret is not needed.
        7. In Syncloud Mood, press "Log in to Spotify" and log in with the Spotify account that owns the developer app.
        8. In Syncloud Mood, press "Connect the Spotify app" and approve the connection in Spotify.
    """.trimIndent()
}
