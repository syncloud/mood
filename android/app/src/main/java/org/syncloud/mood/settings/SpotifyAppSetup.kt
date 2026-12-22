package org.syncloud.mood.settings

import org.syncloud.mood.player.SpotifyApproval

object SpotifyAppSetup {

    const val LOGIN_REDIRECT_URI = "syncloud-mood://login"

    fun entries(packageName: String, sha1: String): List<SetupEntry> = listOf(
        SetupEntry("Redirect URI", LOGIN_REDIRECT_URI),
        SetupEntry("Redirect URI", SpotifyApproval.REDIRECT_URI),
        SetupEntry("Android package", packageName),
        SetupEntry("SHA1 fingerprint", sha1),
    )
}
