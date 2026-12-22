package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.textkey.TextKey
import java.util.concurrent.atomic.AtomicInteger

class FakeDeezer(
    var tracks: List<Track> = emptyList(),
    var artists: List<Artist> = emptyList(),
    val related: MutableMap<Long, List<Artist>> = mutableMapOf(),
    val top: MutableMap<Long, List<Track>> = mutableMapOf(),
    val topFailures: MutableMap<Long, Exception> = mutableMapOf(),
) : DeezerApi {

    val searches = AtomicInteger()

    override suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track> {
        searches.incrementAndGet()
        return tracks.filter { TextKey.artist(it.artist.name) == TextKey.artist(artist) && TextKey.title(it.title) == TextKey.title(title) }
    }

    override suspend fun trackByIsrc(isrc: String): Track? = tracks.firstOrNull { it.isrc == isrc }

    override suspend fun track(id: Long): Track = tracks.firstOrNull { it.id == id } ?: Track()

    override suspend fun searchArtist(name: String): Artist? = artists.firstOrNull { TextKey.artist(it.name) == TextKey.artist(name) }

    override suspend fun relatedArtists(artistId: Long, limit: Int): List<Artist> = related[artistId].orEmpty()

    override suspend fun topTracks(artistId: Long, limit: Int): List<Track> {
        topFailures[artistId]?.let { throw it }
        return top[artistId].orEmpty()
    }
}
