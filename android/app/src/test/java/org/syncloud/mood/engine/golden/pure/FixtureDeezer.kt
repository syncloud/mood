package org.syncloud.mood.engine.golden.pure

import org.syncloud.mood.engine.cube.DeezerApi
import org.syncloud.mood.engine.deezer.Track

class FixtureDeezer(private val case: EnrichCase) : DeezerApi {

    override suspend fun trackByIsrc(isrc: String): Track? = case.byIsrc.firstOrNull { it.isrc == isrc }?.track

    override suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track> =
        case.search.firstOrNull { it.artist == artist && it.title == title }?.tracks.orEmpty()

    override suspend fun track(id: Long): Track = case.tracks.firstOrNull { it.id == id } ?: Track()
}
