package org.syncloud.mood.player

import android.content.Context
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.SpotifyAppRemote

class AppRemoteConnector(private val context: Context) : RemoteConnector {

    override fun isSpotifyInstalled(): Boolean = SpotifyAppRemote.isSpotifyInstalled(context)

    override fun connect(clientId: String, connected: (PlayerRemote) -> Unit, failed: (Throwable) -> Unit) {
        val params = ConnectionParams.Builder(clientId)
            .setRedirectUri(SpotifyApproval.REDIRECT_URI)
            .showAuthView(false)
            .build()
        SpotifyAppRemote.connect(context, params, RemoteConnectionListener({ connected(AppPlayerRemote(it)) }, failed))
    }
}
