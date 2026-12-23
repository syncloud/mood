package org.syncloud.mood.store

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.catalogue.Previews
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.engine.deezer.Album
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.ArtistList
import org.syncloud.mood.engine.deezer.DeezerError
import org.syncloud.mood.engine.deezer.ErrorEnvelope
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.deezer.TrackList
import org.syncloud.mood.catalogue.Artist as CatalogueArtist

class FakeDeezer(private val catalogue: FakeCatalogue, private val media: String) : Route {

    override fun answer(request: RecordedRequest): MockResponse? {
        val url = request.requestUrl ?: return null
        val path = url.encodedPath
        if (!path.startsWith(PREFIX) || request.method != "GET") return null
        val route = path.removePrefix(PREFIX)
        val limit = url.queryParameter("limit")?.toInt() ?: DEFAULT_LIMIT
        val segments = route.trim('/').split('/')
        return when {
            route == "/search" -> searchTracks(url.queryParameter("q").orEmpty(), limit)
            route == "/search/artist" -> searchArtists(url.queryParameter("q").orEmpty(), limit)
            segments.size == 2 && segments[0] == "track" && segments[1].startsWith("isrc:") -> byIsrc(segments[1].removePrefix("isrc:"))
            segments.size == 2 && segments[0] == "track" -> byId(segments[1].toLong())
            segments.size == 3 && segments[0] == "artist" && segments[2] == "related" -> related(segments[1].toLong(), limit)
            segments.size == 3 && segments[0] == "artist" && segments[2] == "top" -> top(segments[1].toLong(), limit)
            else -> null
        }
    }

    private fun searchTracks(query: String, limit: Int): MockResponse {
        val found = FIELDS.find(query)?.let { catalogue.find(it.groupValues[1], it.groupValues[2]) } ?: catalogue.search(query)
        return Replies.json(TrackList.serializer(), TrackList(found.take(limit).map(::track), found.size))
    }

    private fun searchArtists(query: String, limit: Int): MockResponse {
        val found = catalogue.artistsNamed(query)
        return Replies.json(ArtistList.serializer(), ArtistList(found.take(limit).map(::artist), found.size))
    }

    private fun byIsrc(isrc: String): MockResponse {
        val song = catalogue.byIsrc(isrc)
            ?: return Replies.json(ErrorEnvelope.serializer(), ErrorEnvelope(DeezerError("DataException", "no data", NOT_FOUND)))
        return Replies.json(Track.serializer(), track(song))
    }

    private fun byId(id: Long): MockResponse {
        val song = catalogue.byDeezerId(id)
            ?: return Replies.json(ErrorEnvelope.serializer(), ErrorEnvelope(DeezerError("DataException", "no data", NOT_FOUND)))
        return Replies.json(Track.serializer(), track(song))
    }

    private fun related(artistId: Long, limit: Int): MockResponse {
        val artist = catalogue.artistByDeezerId(artistId)
        val related = artist?.let(catalogue::similarArtists).orEmpty()
        return Replies.json(ArtistList.serializer(), ArtistList(related.take(limit).map(::artist), related.size))
    }

    private fun top(artistId: Long, limit: Int): MockResponse {
        val songs = catalogue.artistByDeezerId(artistId)?.let(catalogue::songsBy).orEmpty()
        return Replies.json(TrackList.serializer(), TrackList(songs.take(limit).map(::track), songs.size))
    }

    private fun track(song: Song): Track = Track(
        id = catalogue.deezerId(song),
        readable = true,
        title = song.title,
        titleShort = song.title,
        isrc = catalogue.isrc(song),
        duration = song.seconds,
        rank = song.rank,
        preview = "$media/" + Previews.path(song),
        releaseDate = catalogue.releaseDate(song.album),
        artist = artist(song.artist),
        album = Album(
            id = catalogue.deezerAlbumId(song.album),
            title = song.album.title,
            coverMedium = "$media/covers/${song.album.number}.png",
            releaseDate = catalogue.releaseDate(song.album),
        ),
    )

    private fun artist(artist: CatalogueArtist): Artist =
        Artist(id = catalogue.deezerArtistId(artist), name = artist.name, nbFan = catalogue.songsBy(artist).sumOf { it.rank } / FANS_PER_RANK)

    private companion object {
        const val PREFIX = "/deezer"
        const val DEFAULT_LIMIT = 25
        const val NOT_FOUND = 800
        const val FANS_PER_RANK = 10
        val FIELDS = Regex("artist:\"([^\"]*)\"\\s+track:\"([^\"]*)\"")
    }
}
