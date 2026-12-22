package org.syncloud.mood.host

import android.util.Log
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.IOException

class LogcatLogTest {

    private val sink = RecordingSink()
    private val log = LogcatLog(sink)

    @Test
    fun debugLinesReachLogcat() {
        log.debug("pool resolution failed", "artist", "Muse", "title", "Hysteria")

        assertEquals(listOf(SinkLine(Log.DEBUG, "MoodEngine", "pool resolution failed artist=Muse title=Hysteria", null)), sink.lines)
    }

    @Test
    fun eachLevelKeepsItsPriority() {
        log.info("a")
        log.warn("b")
        log.error("c")

        assertEquals(listOf(Log.INFO, Log.WARN, Log.ERROR), sink.lines.map { it.priority })
    }

    @Test
    fun aFailureIsPassedOnWithItsStackTrace() {
        val failure = IOException("connection reset")

        log.warn("deezer top tracks failed", "artist", "Muse", "error", failure)

        val line = sink.lines.single()
        assertEquals("deezer top tracks failed artist=Muse error=connection reset", line.message)
        assertSame(failure, line.error)
    }

    @Test
    fun aLineWithoutAFailureHasNoStackTrace() {
        log.error("cannot record run result", "error", "plain text")

        assertNull(sink.lines.single().error)
    }
}
