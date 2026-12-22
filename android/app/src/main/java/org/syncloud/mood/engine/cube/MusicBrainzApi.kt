package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.musicbrainz.Recording

interface MusicBrainzApi {
    suspend fun recordingsByIsrc(isrc: String): List<Recording>
    suspend fun searchRecordings(artist: String, title: String): List<Recording>
}
