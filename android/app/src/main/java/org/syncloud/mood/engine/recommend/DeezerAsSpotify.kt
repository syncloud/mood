package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.spotify.Album
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.ExternalIds
import org.syncloud.mood.engine.spotify.Image
import org.syncloud.mood.engine.spotify.Track

object DeezerAsSpotify {

    fun track(id: String, c: Candidate): Track {
        val name = c.deezer.title.ifEmpty { c.title }
        val artist = c.deezer.artist.name.ifEmpty { c.artist }
        val images = if (c.deezer.album.coverMedium.isNotEmpty()) listOf(Image(url = c.deezer.album.coverMedium, width = 250, height = 250)) else emptyList()
        return Track(
            id = id,
            uri = "spotify:track:$id",
            name = name,
            type = "track",
            durationMs = c.durationMs(),
            artists = listOf(Artist(name = artist)),
            album = Album(name = c.deezer.album.title, images = images, releaseDate = c.deezer.released()),
            externalIds = ExternalIds(isrc = c.deezer.isrc),
        )
    }
}
