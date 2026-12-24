package org.syncloud.mood.player

import android.graphics.Bitmap
import com.spotify.protocol.types.PlayerContext
import com.spotify.protocol.types.PlayerState

interface PlayerRemote {
    val isConnected: Boolean
    fun play(uri: String)
    fun resume()
    fun pause()
    fun skipNext()
    fun addToLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit)
    fun removeFromLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit)
    fun libraryState(uri: String, result: (Boolean) -> Unit)
    fun image(imageUri: String, result: (Bitmap) -> Unit)
    fun subscribeToPlayerState(event: (PlayerState) -> Unit, ended: (Throwable) -> Unit)
    fun subscribeToPlayerContext(event: (PlayerContext) -> Unit)
    fun disconnect()
}
