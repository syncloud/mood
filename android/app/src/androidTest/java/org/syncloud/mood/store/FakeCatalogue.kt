package org.syncloud.mood.store

import org.syncloud.mood.catalogue.Album
import org.syncloud.mood.catalogue.Artist
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.engine.textkey.TextKey
import java.util.Random
import java.util.UUID

class FakeCatalogue(val songs: List<Song>, private val similar: Map<Artist, List<Artist>>) {

    val artists: List<Artist> = songs.map { it.artist }.distinct()
    val albums: List<Album> = songs.map { it.album }.distinct()

    fun spotifyId(song: Song): String = base62("track", song.number)

    fun spotifyArtistId(artist: Artist): String = base62("artist", artist.number)

    fun spotifyAlbumId(album: Album): String = base62("album", album.number)

    fun trackUri(song: Song): String = "spotify:track:" + spotifyId(song)

    fun imageUri(album: Album): String = "spotify:image:" + spotifyAlbumId(album)

    fun isrc(song: Song): String = "ZZMOO" + (song.album.year % 100).toString().padStart(2, '0') + song.number.toString().padStart(5, '0')

    fun deezerId(song: Song): Long = DEEZER_TRACKS + song.number

    fun deezerArtistId(artist: Artist): Long = DEEZER_ARTISTS + artist.number

    fun deezerAlbumId(album: Album): Long = DEEZER_ALBUMS + album.number

    fun recordingMbid(song: Song): String = mbid("recording", song.number)

    fun artistMbid(artist: Artist): String = mbid("artist", artist.number)

    fun releaseDate(album: Album): String = "${album.year}-0${1 + album.number % 9}-1${album.number % 10}"

    fun bySpotifyId(id: String): Song? = songs.firstOrNull { spotifyId(it) == id }

    fun byTrackUri(uri: String): Song? = songs.firstOrNull { trackUri(it) == uri }

    fun byIsrc(isrc: String): Song? = songs.firstOrNull { isrc(it).equals(isrc, ignoreCase = true) }

    fun byDeezerId(id: Long): Song? = songs.firstOrNull { deezerId(it) == id }

    fun byRecordingMbid(mbid: String): Song? = songs.firstOrNull { recordingMbid(it) == mbid }

    fun albumBySpotifyId(id: String): Album? = albums.firstOrNull { spotifyAlbumId(it) == id }

    fun albumByDeezerId(id: Long): Album? = albums.firstOrNull { deezerAlbumId(it) == id }

    fun artistByMbid(mbid: String): Artist? = artists.firstOrNull { artistMbid(it) == mbid }

    fun artistByDeezerId(id: Long): Artist? = artists.firstOrNull { deezerArtistId(it) == id }

    fun artistsNamed(name: String): List<Artist> {
        val want = TextKey.artist(name)
        return artists.filter { TextKey.artist(it.name) == want }
    }

    fun songsBy(artist: Artist): List<Song> = songs.filter { it.artist == artist }.sortedByDescending { it.rank }

    fun find(artist: String, title: String): List<Song> {
        val wantArtist = TextKey.artist(artist)
        val wantTitle = TextKey.title(title)
        return songs.filter { TextKey.artist(it.artist.name) == wantArtist && TextKey.title(it.title) == wantTitle }
    }

    fun search(words: String): List<Song> {
        val tokens = words.lowercase().split(' ').filter { it.isNotBlank() }
        return songs.filter { song ->
            val text = (song.artist.name + " " + song.title).lowercase()
            tokens.isNotEmpty() && tokens.all { it in text }
        }
    }

    fun similarArtists(artist: Artist): List<Artist> = similar[artist].orEmpty()

    fun similarSongs(song: Song): List<Song> = similarArtists(song.artist).flatMap { songsBy(it) }

    private fun base62(kind: String, number: Int): String {
        val random = Random(kind.hashCode() * 31L + number)
        return String(CharArray(SPOTIFY_ID_LENGTH) { BASE62[random.nextInt(BASE62.length)] })
    }

    private fun mbid(kind: String, number: Int): String = UUID.nameUUIDFromBytes("syncloud-mood-$kind-$number".toByteArray()).toString()

    private companion object {
        const val SPOTIFY_ID_LENGTH = 22
        const val BASE62 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
        const val DEEZER_TRACKS = 3_100_000L
        const val DEEZER_ARTISTS = 5_000L
        const val DEEZER_ALBUMS = 7_000L
    }
}
