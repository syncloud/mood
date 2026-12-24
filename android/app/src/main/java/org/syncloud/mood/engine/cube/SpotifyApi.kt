package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.spotify.Device
import org.syncloud.mood.engine.spotify.PlayHistory

interface SpotifyApi {
    suspend fun recentlyPlayed(): List<PlayHistory>
    suspend fun devices(): List<Device>
    suspend fun playTracks(deviceId: String, uris: List<String>)
}
