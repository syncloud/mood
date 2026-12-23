package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.musicbrainz.Artist
import org.syncloud.mood.engine.musicbrainz.Recording

class FakeMusicBrainz(
    val byIsrc: MutableMap<String, Recording> = mutableMapOf(),
    val artists: MutableMap<String, Artist> = mutableMapOf(),
) : MusicBrainzApi {

    var calls = 0
        private set

    override suspend fun recordingsByIsrc(isrc: String): List<Recording> {
        calls++
        return listOfNotNull(byIsrc[isrc])
    }

    override suspend fun searchArtist(name: String): Artist? {
        calls++
        return artists[name]
    }
}
