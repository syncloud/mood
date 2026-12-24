package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.recommend.SpotifyApi
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.spotify.Track

class WorldSpotify(private val world: RunWorld) : SpotifyApi {

    private val lock = Any()
    private val created = mutableListOf<String>()
    private val playlists = world.playlists.toMutableList()
    private val replaced = HashMap<String, List<String>>()

    fun created(): List<String> = synchronized(lock) { created.toList() }

    fun replaced(): Map<String, List<String>> = synchronized(lock) { HashMap(replaced) }

    override suspend fun savedTracks(limit: Int): List<SavedTrack> = world.saved

    override suspend fun topTracks(timeRange: String): List<Track> = world.tops

    override suspend fun topArtists(timeRange: String): List<Artist> = world.artists

    override suspend fun recentlyPlayed(): List<PlayHistory> = world.recent

    override suspend fun searchTracks(query: String, limit: Int): List<Track> {
        val out = mutableListOf<Track>()
        for (t in world.catalog) {
            if (query.startsWith("isrc:")) {
                if (t.externalIds.isrc == query.removePrefix("isrc:")) out += t
                continue
            }
            if (query.contains("track:\"" + t.name + "\"")) out += t
        }
        return out
    }

    override suspend fun track(id: String): Track =
        world.catalog.firstOrNull { it.id == id } ?: throw SpotifyApiException(404, "not found", "", "")

    override suspend fun myPlaylists(): List<Playlist> = synchronized(lock) { playlists.toList() }

    override suspend fun createPlaylist(name: String, description: String): Playlist = synchronized(lock) {
        val n = created.size + 1
        created += name
        val playlist = Playlist(id = "pl$n", uri = "spotify:playlist:pl$n", name = name)
        playlists += playlist
        playlist
    }

    override suspend fun replacePlaylistItems(playlistId: String, uris: List<String>) {
        synchronized(lock) { replaced[playlistId] = uris.toList() }
    }

    override suspend fun libraryContains(uris: List<String>): List<Boolean> = uris.map { world.followed }
}
