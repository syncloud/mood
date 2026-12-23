package org.syncloud.mood.engine.golden.pure

import org.syncloud.mood.engine.cube.MusicBrainzApi
import org.syncloud.mood.engine.musicbrainz.Recording

class FixtureMusicBrainz(private val case: EnrichCase) : MusicBrainzApi {

    override suspend fun recordingsByIsrc(isrc: String): List<Recording> =
        case.mbByIsrc.firstOrNull { it.isrc == isrc }?.recordings.orEmpty()

    override suspend fun searchRecordings(artist: String, title: String): List<Recording> =
        case.mbSearch.firstOrNull { it.artist == artist && it.title == title }?.recordings.orEmpty()
}
