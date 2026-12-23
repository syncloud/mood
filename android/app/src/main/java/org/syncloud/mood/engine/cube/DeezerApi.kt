package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.deezer.Track

interface DeezerApi {
    suspend fun trackByIsrc(isrc: String): Track?
    suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track>
    suspend fun track(id: Long): Track
}
