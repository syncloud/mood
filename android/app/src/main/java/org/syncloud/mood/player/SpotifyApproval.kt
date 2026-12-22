package org.syncloud.mood.player

import android.app.Activity
import android.content.Intent
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse

object SpotifyApproval {

    const val REDIRECT_URI = "syncloud-mood://remote"
    private const val SCOPE = "app-remote-control"

    fun intent(activity: Activity, clientId: String): Intent {
        val request = AuthorizationRequest.Builder(clientId, AuthorizationResponse.Type.TOKEN, REDIRECT_URI)
            .setScopes(arrayOf(SCOPE))
            .setShowDialog(false)
            .build()
        return AuthorizationClient.createLoginActivityIntent(activity, request)
    }
}
