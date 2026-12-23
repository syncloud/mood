package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.musicbrainz.Artist
import org.syncloud.mood.engine.musicbrainz.ArtistCredit
import org.syncloud.mood.engine.musicbrainz.Recording
import java.io.IOException
import java.time.Duration
import java.time.Instant

class MbidResolverTest {

    private val musicBrainz = FakeMusicBrainz()
    private val cache = MemoryMbids()
    private val log = RecordingLog()

    @Volatile
    private var now: Instant = Instant.parse("2026-12-17T12:00:00Z")

    private val resolver = MbidResolver(musicBrainz, cache, { now }, log)

    @Test
    fun aMissWithinThirtyDaysIsNotAskedAgain() = runBlocking {
        resolver.recording("K1")
        now = now.plus(Duration.ofDays(29))

        val entry = resolver.recording("K1")

        assertEquals("", entry.recordingMbid)
        assertEquals(1, musicBrainz.calls)
    }

    @Test
    fun aMissOlderThanThirtyDaysIsAskedAgain() = runBlocking {
        resolver.artist("Radiohead")
        musicBrainz.artists["Radiohead"] = Artist(id = "ra", name = "Radiohead")
        now = now.plus(Duration.ofDays(31))

        val entry = resolver.artist("Radiohead")

        assertEquals("ra", entry.artistMbid)
        assertEquals(2, musicBrainz.calls)
        assertEquals("ra", cache.entries.getValue("artist:radiohead").artistMbid)
    }

    @Test
    fun aHitIsKeptPastThirtyDays() = runBlocking {
        val radiohead = listOf(ArtistCredit(name = "Radiohead", artist = Artist(id = "ra", name = "Radiohead")))
        musicBrainz.byIsrc["K1"] = Recording(id = "rk", title = "Karma Police", artistCredit = radiohead)
        resolver.recording("K1")
        now = now.plus(Duration.ofDays(400))

        val entry = resolver.recording("k1")

        assertEquals("rk", entry.recordingMbid)
        assertEquals("ra", entry.artistMbid)
        assertEquals(1, musicBrainz.calls)
    }

    @Test
    fun anUnreadableCacheAsksMusicBrainzAndSaysSo() = runBlocking {
        musicBrainz.artists["Muse"] = Artist(id = "mu", name = "Muse")
        cache.readFailure = IOException("database is locked")

        val entry = resolver.artist("Muse")

        assertEquals("mu", entry.artistMbid)
        assertEquals(1, musicBrainz.calls)
        val warning = log.at(RecordingLog.WARN).single()
        assertEquals("musicbrainz id cache read failed, asking musicbrainz", warning.message)
        assertTrue(warning.error is IOException)
    }
}
