package org.syncloud.mood.player

import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote

class RemoteConnectionListener(
    private val connected: (SpotifyAppRemote) -> Unit,
    private val failed: (Throwable) -> Unit,
) : Connector.ConnectionListener {

    override fun onConnected(appRemote: SpotifyAppRemote) = connected(appRemote)

    override fun onFailure(error: Throwable) = failed(error)
}
