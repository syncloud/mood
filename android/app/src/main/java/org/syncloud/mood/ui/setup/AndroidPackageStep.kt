package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable
import org.syncloud.mood.player.SpotifyApproval
import org.syncloud.mood.settings.SpotifyAppSetup
import org.syncloud.mood.setup.SpotifyDashboard

@Composable
fun AndroidPackageStep(clientId: String, reusedApp: Boolean, packageName: String, sha1: String, onOpenUrl: (String) -> Unit, onCopy: (String) -> Unit) {
    StepTitle("Add the Android package")
    StepText("In your app's settings press Edit, add these under Android packages and Save.")
    PrimaryButton("Open app settings", { onOpenUrl(SpotifyDashboard.appSettings(clientId)) })
    CopyValue("Package name", packageName, onCopy)
    CopyValue("SHA1 fingerprint", sha1, onCopy)
    if (reusedApp) {
        StepText("Also add both Redirect URIs:")
        CopyValue("Redirect URI", SpotifyAppSetup.LOGIN_REDIRECT_URI, onCopy)
        CopyValue("Redirect URI", SpotifyApproval.REDIRECT_URI, onCopy)
    }
}
