package org.syncloud.mood.store

import kotlinx.serialization.builtins.ListSerializer
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.engine.listenbrainz.SimilarArtist
import org.syncloud.mood.engine.listenbrainz.SimilarRecording
import org.syncloud.mood.engine.listenbrainz.SpotifyMapping

class FakeListenBrainz(private val catalogue: FakeCatalogue) : Route {

    override fun answer(request: RecordedRequest): MockResponse? {
        val url = request.requestUrl ?: return null
        val path = url.encodedPath
        if (!path.startsWith(PREFIX) || request.method != "GET") return null
        return when (path.removePrefix(PREFIX)) {
            "/similar-recordings/json" -> similarRecordings(url.queryParameter("recording_mbids").orEmpty())
            "/similar-artists/json" -> similarArtists(url.queryParameter("artist_mbids").orEmpty())
            "/spotify-id-from-mbid/json" -> spotifyIds(url.queryParameter("recording_mbid").orEmpty())
            else -> null
        }
    }

    private fun similarRecordings(mbid: String): MockResponse {
        val song = catalogue.byRecordingMbid(mbid)
        val similar = song?.let(catalogue::similarSongs).orEmpty().mapIndexed { i, other ->
            SimilarRecording(
                recordingMbid = catalogue.recordingMbid(other),
                recordingName = other.title,
                artistCreditName = other.artist.name,
                releaseName = other.album.title,
                score = (TOP_SCORE - i * SCORE_STEP).toDouble(),
                referenceMbid = mbid,
            )
        }
        return Replies.json(ListSerializer(SimilarRecording.serializer()), similar)
    }

    private fun similarArtists(mbid: String): MockResponse {
        val artist = catalogue.artistByMbid(mbid)
        val similar = artist?.let(catalogue::similarArtists).orEmpty().mapIndexed { i, other ->
            SimilarArtist(name = other.name, score = (TOP_SCORE - i * SCORE_STEP).toDouble(), referenceMbid = mbid)
        }
        return Replies.json(ListSerializer(SimilarArtist.serializer()), similar)
    }

    private fun spotifyIds(mbid: String): MockResponse {
        val song = catalogue.byRecordingMbid(mbid)
        val mappings = listOfNotNull(song).map {
            SpotifyMapping(
                recordingMbid = mbid,
                artistName = it.artist.name,
                releaseName = it.album.title,
                trackName = it.title,
                spotifyTrackIds = listOf(catalogue.spotifyId(it)),
            )
        }
        return Replies.json(ListSerializer(SpotifyMapping.serializer()), mappings)
    }

    private companion object {
        const val PREFIX = "/listenbrainz"
        const val TOP_SCORE = 120
        const val SCORE_STEP = 9
    }
}
