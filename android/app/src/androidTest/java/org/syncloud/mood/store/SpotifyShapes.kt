package org.syncloud.mood.store

import org.syncloud.mood.catalogue.Artist
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.engine.spotify.Album
import org.syncloud.mood.engine.spotify.ExternalIds
import org.syncloud.mood.engine.spotify.Image
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.spotify.Artist as SpotifyArtist

class SpotifyShapes(private val catalogue: FakeCatalogue, private val media: String) {

    fun track(song: Song): Track = Track(
        id = catalogue.spotifyId(song),
        uri = catalogue.trackUri(song),
        name = song.title,
        type = "track",
        durationMs = song.seconds * 1000,
        artists = listOf(artist(song.artist)),
        album = Album(
            id = catalogue.spotifyAlbumId(song.album),
            name = song.album.title,
            images = listOf(Image(url = "$media/covers/${song.album.number}.png", width = COVER_SIZE, height = COVER_SIZE)),
            releaseDate = catalogue.releaseDate(song.album),
        ),
        externalIds = ExternalIds(isrc = catalogue.isrc(song)),
    )

    fun artist(artist: Artist): SpotifyArtist = SpotifyArtist(
        id = catalogue.spotifyArtistId(artist),
        uri = "spotify:artist:" + catalogue.spotifyArtistId(artist),
        name = artist.name,
    )

    fun playlist(playlist: FakePlaylist): Playlist = Playlist(id = playlist.id, uri = playlist.uri, name = playlist.name)

    companion object {
        const val COVER_SIZE = 300
    }
}
