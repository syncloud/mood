package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.listenbrainz.SimilarArtist
import org.syncloud.mood.engine.listenbrainz.SimilarRecording

class FakeListenBrainz(
    val recordings: MutableMap<String, List<SimilarRecording>> = mutableMapOf(),
    val artists: MutableMap<String, List<SimilarArtist>> = mutableMapOf(),
    val spotify: MutableMap<String, List<String>> = mutableMapOf(),
) : ListenBrainzApi {

    override suspend fun similarRecordings(recordingMbid: String): List<SimilarRecording> = recordings[recordingMbid].orEmpty()

    override suspend fun similarArtists(artistMbid: String): List<SimilarArtist> = artists[artistMbid].orEmpty()

    override suspend fun spotifyIds(recordingMbid: String): List<String> = spotify[recordingMbid].orEmpty()
}
