package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.Track

interface SpotifyApi {
    suspend fun savedTracks(limit: Int): List<SavedTrack>
    suspend fun topTracks(timeRange: String): List<Track>
    suspend fun topArtists(timeRange: String): List<Artist>
    suspend fun recentlyPlayed(): List<PlayHistory>
    suspend fun searchTracks(query: String, limit: Int): List<Track>
    suspend fun track(id: String): Track
    suspend fun myPlaylists(): List<Playlist>
    suspend fun createPlaylist(name: String, description: String): Playlist
    suspend fun replacePlaylistItems(playlistId: String, uris: List<String>)
    suspend fun libraryContains(uris: List<String>): List<Boolean>
}
