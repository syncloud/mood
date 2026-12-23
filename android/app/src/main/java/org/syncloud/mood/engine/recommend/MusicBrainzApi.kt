package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.musicbrainz.Artist
import org.syncloud.mood.engine.musicbrainz.Recording

interface MusicBrainzApi {
    suspend fun recordingsByIsrc(isrc: String): List<Recording>
    suspend fun searchArtist(name: String): Artist?
}
