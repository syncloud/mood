package org.syncloud.mood.player

import android.graphics.Bitmap
import com.spotify.protocol.types.PlayerContext
import com.spotify.protocol.types.PlayerState

class FakeRemote : PlayerRemote {

    override var isConnected = true
    var disconnected = false
        private set
    var skips = 0
        private set
    val played = mutableListOf<String>()
    val saves = mutableListOf<PendingSave>()
    val libraryQueries = mutableListOf<PendingLibrary>()
    val images = mutableListOf<String>()
    private var playerEvents: ((PlayerState) -> Unit)? = null
    private var playerEnded: ((Throwable) -> Unit)? = null

    override fun play(uri: String) {
        played += uri
    }

    override fun resume() = Unit

    override fun pause() = Unit

    override fun skipNext() {
        skips++
    }

    override fun addToLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit) {
        saves += PendingSave(uri, true, saved, failed)
    }

    override fun removeFromLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit) {
        saves += PendingSave(uri, false, saved, failed)
    }

    override fun libraryState(uri: String, result: (Boolean) -> Unit) {
        libraryQueries += PendingLibrary(uri, result)
    }

    override fun image(imageUri: String, result: (Bitmap) -> Unit) {
        images += imageUri
    }

    override fun subscribeToPlayerState(event: (PlayerState) -> Unit, ended: (Throwable) -> Unit) {
        playerEvents = event
        playerEnded = ended
    }

    override fun subscribeToPlayerContext(event: (PlayerContext) -> Unit) = Unit

    override fun disconnect() {
        disconnected = true
    }

    fun emit(state: PlayerState) {
        playerEvents?.invoke(state)
    }

    fun end(error: Throwable) {
        playerEnded?.invoke(error)
    }
}
