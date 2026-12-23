package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable
import org.syncloud.mood.player.SpotifyApproval
import org.syncloud.mood.settings.SpotifyAppSetup

@Composable
fun CreateAppStep(packageName: String, sha1: String, onCopy: (String) -> Unit) {
    StepTitle("Create an app")
    StepText("Press Create app. Any name and description.")
    StepText("Add both Redirect URIs:")
    CopyValue("Redirect URI", SpotifyAppSetup.LOGIN_REDIRECT_URI, onCopy)
    CopyValue("Redirect URI", SpotifyApproval.REDIRECT_URI, onCopy)
    StepText("Tick Web API and Android, agree to the terms and Save.")
    MoreInfo("Asked for an Android package?") {
        CopyValue("Package name", packageName, onCopy)
        CopyValue("SHA1 fingerprint", sha1, onCopy)
    }
}
