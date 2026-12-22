package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.musicbrainz.Recording

class FakeMusicBrainz(
    val byIsrc: Map<String, List<Recording>> = emptyMap(),
    val search: Map<String, List<Recording>> = emptyMap(),
) : MusicBrainzApi {

    var error: Exception? = null

    override suspend fun recordingsByIsrc(isrc: String): List<Recording> {
        error?.let { throw it }
        return byIsrc[isrc].orEmpty()
    }

    override suspend fun searchRecordings(artist: String, title: String): List<Recording> {
        error?.let { throw it }
        return search["$artist|$title"].orEmpty()
    }
}
