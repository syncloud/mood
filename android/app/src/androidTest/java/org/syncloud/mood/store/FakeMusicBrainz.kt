package org.syncloud.mood.store

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.engine.musicbrainz.Artist
import org.syncloud.mood.engine.musicbrainz.ArtistCredit
import org.syncloud.mood.engine.musicbrainz.ArtistSearchResponse
import org.syncloud.mood.engine.musicbrainz.IsrcResponse
import org.syncloud.mood.engine.musicbrainz.Recording
import org.syncloud.mood.engine.musicbrainz.RecordingSearchResponse

class FakeMusicBrainz(private val catalogue: FakeCatalogue) : Route {

    override fun answer(request: RecordedRequest): MockResponse? {
        val url = request.requestUrl ?: return null
        val path = url.encodedPath
        if (!path.startsWith(PREFIX) || request.method != "GET") return null
        val route = path.removePrefix(PREFIX)
        val query = url.queryParameter("query").orEmpty()
        return when {
            route.startsWith("/isrc/") -> isrc(route.removePrefix("/isrc/"))
            route == "/recording" -> recordings(query)
            route == "/artist" -> artists(query)
            else -> null
        }
    }

    private fun isrc(isrc: String): MockResponse {
        val song = catalogue.byIsrc(isrc) ?: return Replies.status(404)
        return Replies.json(IsrcResponse.serializer(), IsrcResponse(isrc, listOf(recording(song))))
    }

    private fun recordings(query: String): MockResponse {
        val found = RECORDING.find(query)?.let { catalogue.find(it.groupValues[2], it.groupValues[1]) }.orEmpty()
        return Replies.json(RecordingSearchResponse.serializer(), RecordingSearchResponse(found.map(::recording)))
    }

    private fun artists(query: String): MockResponse {
        val name = ARTIST.find(query)?.groupValues?.get(1).orEmpty()
        val found = catalogue.artistsNamed(name).map { Artist(id = catalogue.artistMbid(it), name = it.name, score = PERFECT) }
        return Replies.json(ArtistSearchResponse.serializer(), ArtistSearchResponse(found))
    }

    private fun recording(song: Song): Recording = Recording(
        id = catalogue.recordingMbid(song),
        title = song.title,
        length = song.seconds * 1000,
        firstReleaseDate = catalogue.releaseDate(song.album),
        artistCredit = listOf(ArtistCredit(name = song.artist.name, artist = Artist(id = catalogue.artistMbid(song.artist), name = song.artist.name))),
    )

    private companion object {
        const val PREFIX = "/musicbrainz/ws/2"
        const val PERFECT = 100
        val RECORDING = Regex("recording:\"([^\"]*)\" AND artist:\"([^\"]*)\"")
        val ARTIST = Regex("artist:\"([^\"]*)\"")
    }
}
