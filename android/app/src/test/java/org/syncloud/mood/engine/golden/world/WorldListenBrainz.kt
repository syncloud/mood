package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.listenbrainz.SimilarArtist
import org.syncloud.mood.engine.listenbrainz.SimilarRecording
import org.syncloud.mood.engine.recommend.ListenBrainzApi

class WorldListenBrainz(private val world: RunWorld) : ListenBrainzApi {

    override suspend fun similarRecordings(recordingMbid: String): List<SimilarRecording> =
        world.similarRecordings.firstOrNull { it.mbid == recordingMbid }?.recordings.orEmpty()

    override suspend fun similarArtists(artistMbid: String): List<SimilarArtist> =
        world.similarArtists.firstOrNull { it.mbid == artistMbid }?.artists.orEmpty()

    override suspend fun spotifyIds(recordingMbid: String): List<String> =
        world.spotifyIds.firstOrNull { it.mbid == recordingMbid }?.ids.orEmpty()
}
