package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CompletableDeferred
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.spotify.Track

class FakeSpotify : SpotifyApi {

    private val lock = Any()

    val saved = mutableListOf<SavedTrack>()
    var tops: List<Track> = emptyList()
    var artists: List<Artist> = emptyList()
    val topsByRange = mutableMapOf<String, List<Track>>()
    val artistsByRange = mutableMapOf<String, List<Artist>>()
    val rangeFailures = mutableMapOf<String, Exception>()
    var recent: List<PlayHistory> = emptyList()
    var recentFailure: Exception? = null
    val catalog = LinkedHashMap<String, Track>()
    val searches = mutableListOf<String>()
    val lookups = mutableListOf<String>()
    var lookupFailure: Exception? = null
    val playlists = mutableListOf<Playlist>()
    val created = mutableListOf<String>()
    val replaced = mutableMapOf<String, List<String>>()
    val replaceFailures = ArrayDeque<Exception>()
    var followed = true
    var followFailure: Exception? = null
    var gate: CompletableDeferred<Unit>? = null
    var savedFailure: Exception? = null

    fun addCatalog(track: Track) {
        catalog[track.id] = track
    }

    override suspend fun savedTracks(limit: Int): List<SavedTrack> {
        gate?.await()
        savedFailure?.let { throw it }
        return saved.toList()
    }

    override suspend fun topTracks(timeRange: String): List<Track> {
        rangeFailures[timeRange]?.let { throw it }
        return topsByRange[timeRange] ?: tops
    }

    override suspend fun topArtists(timeRange: String): List<Artist> {
        rangeFailures[timeRange]?.let { throw it }
        return artistsByRange[timeRange] ?: artists
    }

    override suspend fun recentlyPlayed(): List<PlayHistory> {
        recentFailure?.let { throw it }
        return recent
    }

    override suspend fun searchTracks(query: String, limit: Int): List<Track> = synchronized(lock) {
        searches += query
        lookupFailure?.let { throw it }
        catalog.values.filter { t ->
            if (query.startsWith("isrc:")) t.externalIds.isrc == query.removePrefix("isrc:") else query.contains("track:\"${t.name}\"")
        }
    }

    override suspend fun track(id: String): Track = synchronized(lock) {
        lookups += id
        lookupFailure?.let { throw it }
        catalog[id] ?: throw SpotifyApiException(404, "not found", "", "/tracks/$id")
    }

    override suspend fun myPlaylists(): List<Playlist> = playlists.toList()

    override suspend fun createPlaylist(name: String, description: String): Playlist {
        created += name
        val playlist = Playlist(id = "pl1", uri = "spotify:playlist:pl1", name = name)
        playlists += playlist
        return playlist
    }

    override suspend fun replacePlaylistItems(playlistId: String, uris: List<String>) {
        replaceFailures.removeFirstOrNull()?.let { throw it }
        replaced[playlistId] = uris.toList()
    }

    override suspend fun libraryContains(uris: List<String>): List<Boolean> {
        followFailure?.let { throw it }
        return List(uris.size) { followed }
    }
}
