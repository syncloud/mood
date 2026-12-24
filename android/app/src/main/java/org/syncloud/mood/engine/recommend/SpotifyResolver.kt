package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.spotify.TrackMatch
import org.syncloud.mood.engine.textkey.Unquote

class SpotifyResolver(
    private val spotify: SpotifyApi,
    private val listenBrainz: ListenBrainzApi,
    private val log: EngineLog,
) {

    suspend fun resolve(c: Candidate): Track? {
        if (c.recordingMbid.isNotEmpty()) {
            val ids = try {
                listenBrainz.spotifyIds(c.recordingMbid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.warn("listenbrainz spotify mapping failed", "mbid", c.recordingMbid, "error", e)
                emptyList()
            }
            for (id in ids.take(2)) {
                val t = try {
                    spotify.track(id)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (SpotifyFailure.fatal(e)) throw e
                    continue
                }
                TrackMatch.firstByArtist(listOf(t), c.artist)?.let { return it }
            }
        }
        val isrc = c.isrc()
        if (isrc.isNotEmpty()) {
            val tracks = spotify.searchTracks("isrc:$isrc", 5)
            TrackMatch.bestMatch(tracks, c.title, c.artist, c.durationMs())?.let { return it }
            TrackMatch.firstByArtist(tracks, c.artist)?.let { return it }
        }
        val query = "track:\"${Unquote.of(c.title)}\" artist:\"${Unquote.of(c.artist)}\""
        val tracks = spotify.searchTracks(query, 10)
        return TrackMatch.bestMatch(tracks, c.title, c.artist, c.durationMs())
    }

    suspend fun resolveCheap(c: Candidate): Track? {
        if (c.recordingMbid.isNotEmpty() && c.hasDeezer) {
            val ids = try {
                listenBrainz.spotifyIds(c.recordingMbid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.debug("listenbrainz spotify mapping failed", "mbid", c.recordingMbid, "error", e)
                emptyList()
            }
            if (ids.isNotEmpty() && ids[0].isNotEmpty()) return DeezerAsSpotify.track(ids[0], c)
        }
        val isrc = c.isrc()
        if (isrc.isEmpty()) return null
        val tracks = spotify.searchTracks("isrc:$isrc", 5)
        return TrackMatch.bestMatch(tracks, c.title, c.artist, c.durationMs()) ?: TrackMatch.firstByArtist(tracks, c.artist)
    }
}
