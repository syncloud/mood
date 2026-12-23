package org.syncloud.mood.player

import android.graphics.Bitmap
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.client.Subscription
import com.spotify.protocol.types.Image
import com.spotify.protocol.types.ImageUri
import com.spotify.protocol.types.PlayerContext
import com.spotify.protocol.types.PlayerState

class AppPlayerRemote(private val appRemote: SpotifyAppRemote) : PlayerRemote {

    private val subscriptions = mutableListOf<Subscription<*>>()

    override val isConnected: Boolean
        get() = appRemote.isConnected

    override fun play(uri: String) {
        appRemote.playerApi.play(uri)
    }

    override fun resume() {
        appRemote.playerApi.resume()
    }

    override fun pause() {
        appRemote.playerApi.pause()
    }

    override fun skipNext() {
        appRemote.playerApi.skipNext()
    }

    override fun addToLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit) {
        appRemote.userApi.addToLibrary(uri)
            .setResultCallback { saved() }
            .setErrorCallback { failed(it) }
    }

    override fun removeFromLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit) {
        appRemote.userApi.removeFromLibrary(uri)
            .setResultCallback { saved() }
            .setErrorCallback { failed(it) }
    }

    override fun libraryState(uri: String, result: (Boolean) -> Unit) {
        appRemote.userApi.getLibraryState(uri).setResultCallback { result(it.isAdded) }
    }

    override fun image(imageUri: String, result: (Bitmap) -> Unit) {
        appRemote.imagesApi.getImage(ImageUri(imageUri), Image.Dimension.LARGE).setResultCallback { result(it) }
    }

    override fun subscribeToPlayerState(event: (PlayerState) -> Unit, ended: (Throwable) -> Unit) {
        val subscription = appRemote.playerApi.subscribeToPlayerState()
        subscription.setEventCallback { event(it) }
        subscription.setErrorCallback { ended(it) }
        subscriptions += subscription
    }

    override fun subscribeToPlayerContext(event: (PlayerContext) -> Unit) {
        val subscription = appRemote.playerApi.subscribeToPlayerContext()
        subscription.setEventCallback { event(it) }
        subscriptions += subscription
    }

    override fun disconnect() {
        subscriptions.forEach { it.cancel() }
        subscriptions.clear()
        SpotifyAppRemote.disconnect(appRemote)
    }
}
