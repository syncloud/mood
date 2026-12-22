package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.listenbrainz.SimilarArtist
import org.syncloud.mood.engine.listenbrainz.SimilarRecording

interface ListenBrainzApi {
    suspend fun similarRecordings(recordingMbid: String): List<SimilarRecording>
    suspend fun similarArtists(artistMbid: String): List<SimilarArtist>
    suspend fun spotifyIds(recordingMbid: String): List<String>
}
