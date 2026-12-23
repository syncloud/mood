package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.listenbrainz.SimilarArtist
import org.syncloud.mood.engine.log.RecordingLog
import java.io.IOException
import java.time.Instant

class CandidateSourceTest {

    private val listenBrainz = FakeListenBrainz()
    private val deezer = FakeDeezer()
    private val log = RecordingLog()
    private val source = CandidateSource(
        listenBrainz,
        deezer,
        MbidResolver(FakeMusicBrainz(), MemoryMbids(), { Instant.parse("2026-12-17T12:00:00Z") }, log),
        log,
    )

    @Test
    fun aSimilarArtistWhoseTopTracksFailIsLoggedAndSkipped() = runBlocking {
        listenBrainz.artists["ra"] = listOf(SimilarArtist(name = "Pixies", score = 10.0))
        deezer.artists = listOf(Artist(id = 10, name = "Radiohead"), Artist(id = 11, name = "Pixies"), Artist(id = 12, name = "Muse"))
        deezer.topFailures[11] = IOException("deezer timeout")
        deezer.related[10] = listOf(Artist(id = 12, name = "Muse"))
        deezer.top[12] = listOf(World.deezerTrack(6, "Hysteria", "Muse", "M1", 500000))
        val set = CandidateSet()

        source.collect(emptyList(), listOf(ArtistRef(name = "Radiohead", mbid = "ra", weight = 1.0)), set, 10, 4)

        assertEquals(listOf("Hysteria"), set.ranked().map { it.title })
        val warning = log.at(RecordingLog.WARN).single()
        assertEquals("deezer top tracks of a similar artist failed", warning.message)
        assertTrue(warning.line, warning.line.contains("artist=Pixies"))
        assertTrue(warning.error is IOException)
    }
}
