package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.musicbrainz.Artist
import org.syncloud.mood.engine.musicbrainz.Recording
import org.syncloud.mood.engine.recommend.MusicBrainzApi
import java.util.concurrent.atomic.AtomicInteger

class WorldMusicBrainz(private val world: RunWorld) : MusicBrainzApi {

    val calls = AtomicInteger()

    override suspend fun recordingsByIsrc(isrc: String): List<Recording> {
        calls.incrementAndGet()
        return world.recordings.firstOrNull { it.isrc == isrc }?.let { listOf(it.recording) }.orEmpty()
    }

    override suspend fun searchArtist(name: String): Artist? {
        calls.incrementAndGet()
        return world.mbArtists.firstOrNull { it.name == name }?.artist
    }
}
