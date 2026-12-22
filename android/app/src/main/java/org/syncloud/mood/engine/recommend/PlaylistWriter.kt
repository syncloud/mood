package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import org.syncloud.mood.engine.cube.PlaylistApi
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.SpotifyApiException
import org.syncloud.mood.engine.store.SettingsTable

class PlaylistWriter(
    private val spotify: SpotifyApi,
    private val settings: SettingsTable,
    private val target: PlaylistTarget,
    private val log: EngineLog,
) : PlaylistApi {

    override suspend fun write(uris: List<String>): String {
        var id = settings.get(target.idKey)
        var uri = settings.get(target.uriKey)
        if (id.isNotEmpty() && uri.isNotEmpty()) {
            try {
                val followed = spotify.libraryContains(listOf(uri))
                if (followed.size == 1 && !followed[0]) {
                    log.info("playlist was removed by the user, creating a new one", "playlist", uri)
                    id = ""
                    uri = ""
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.warn("cannot check playlist follow state", "error", e)
            }
        }
        if (id.isEmpty()) {
            val playlist = findOrCreate()
            id = playlist.id
            uri = playlist.uri
        }
        try {
            spotify.replacePlaylistItems(id, uris)
        } catch (e: Exception) {
            if (!SpotifyApiException.isStatus(e, 404) && !SpotifyApiException.isStatus(e, 403)) throw e
            val playlist = spotify.createPlaylist(target.name, target.description)
            id = playlist.id
            uri = playlist.uri
            spotify.replacePlaylistItems(id, uris)
        }
        settings.set(target.idKey, id)
        settings.set(target.uriKey, uri)
        return uri
    }

    private suspend fun findOrCreate(): Playlist {
        val playlists = spotify.myPlaylists()
        playlists.firstOrNull { it.name == target.name }?.let { return it }
        return spotify.createPlaylist(target.name, target.description)
    }

    companion object {
        const val DISCOVER_DESCRIPTION = "Fresh picks from Syncloud Mood, rebuilt from your likes, skips and dislikes."
        const val NOW_DESCRIPTION = "Songs Syncloud Mood picked for the spot you chose on the cube."
    }
}
