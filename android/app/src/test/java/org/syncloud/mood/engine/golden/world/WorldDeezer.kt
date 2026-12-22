package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.recommend.DeezerApi
import org.syncloud.mood.engine.textkey.TextKey

class WorldDeezer(private val world: RunWorld) : DeezerApi {

    override suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track> =
        world.deezerTracks.filter { TextKey.artist(it.artist.name) == TextKey.artist(artist) && TextKey.title(it.title) == TextKey.title(title) }

    override suspend fun trackByIsrc(isrc: String): Track? = world.deezerTracks.firstOrNull { it.isrc == isrc }

    override suspend fun track(id: Long): Track = world.deezerTracks.firstOrNull { it.id == id } ?: Track()

    override suspend fun searchArtist(name: String): Artist? =
        world.deezerArtists.firstOrNull { TextKey.artist(it.name) == TextKey.artist(name) }

    override suspend fun relatedArtists(artistId: Long, limit: Int): List<Artist> =
        world.related.firstOrNull { it.id == artistId }?.artists.orEmpty()

    override suspend fun topTracks(artistId: Long, limit: Int): List<Track> =
        world.top.firstOrNull { it.id == artistId }?.tracks.orEmpty()
}
