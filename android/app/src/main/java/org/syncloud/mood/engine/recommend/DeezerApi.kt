package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track

interface DeezerApi {
    suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track>
    suspend fun trackByIsrc(isrc: String): Track?
    suspend fun track(id: Long): Track
    suspend fun searchArtist(name: String): Artist?
    suspend fun relatedArtists(artistId: Long, limit: Int): List<Artist>
    suspend fun topTracks(artistId: Long, limit: Int): List<Track>
}
