package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.spotify.Device
import org.syncloud.mood.engine.spotify.PlayHistory

class FakeSpotify(
    private val history: List<PlayHistory> = emptyList(),
    private val devices: List<Device> = emptyList(),
    private val devicesError: Exception? = null,
    private val playError: Exception? = null,
    private val journal: MutableList<String>? = null,
) : SpotifyApi {

    var played: List<String> = emptyList()
        private set
    var device: String = ""
        private set

    override suspend fun recentlyPlayed(): List<PlayHistory> = history

    override suspend fun devices(): List<Device> {
        devicesError?.let { throw it }
        return devices
    }

    override suspend fun playTracks(deviceId: String, uris: List<String>) {
        journal?.add("play")
        playError?.let { throw it }
        device = deviceId
        played = uris
    }
}
