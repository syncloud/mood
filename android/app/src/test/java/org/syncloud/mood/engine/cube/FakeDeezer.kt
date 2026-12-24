package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.deezer.Track

class FakeDeezer : DeezerApi {

    val byIsrc = mutableMapOf<String, Track>()
    val search = mutableMapOf<String, List<Track>>()
    val tracks = mutableMapOf<Long, Track>()
    var error: Exception? = null
    val calls = mutableListOf<String>()

    override suspend fun trackByIsrc(isrc: String): Track? {
        calls += "isrc:$isrc"
        error?.let { throw it }
        return byIsrc[isrc]
    }

    override suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track> {
        calls += "search:$artist|$title"
        error?.let { throw it }
        return search["$artist|$title"].orEmpty()
    }

    override suspend fun track(id: Long): Track {
        calls += "track"
        error?.let { throw it }
        return tracks[id] ?: Track()
    }
}
