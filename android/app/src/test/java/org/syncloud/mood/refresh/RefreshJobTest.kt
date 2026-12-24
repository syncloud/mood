package org.syncloud.mood.refresh

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.host.EngineUnavailableException
import org.syncloud.mood.log.MemoryLog
import java.io.IOException

class RefreshJobTest {

    private val log = MemoryLog()

    @Test
    fun aLoggedOutAccountIsLeftAlone() = runTest {
        val refresher = ScriptedRefresher()
        val job = RefreshJob({ false }, refresher, log)

        assertEquals(RefreshResult.SUCCESS, job.run(0) { })
        assertEquals(0, refresher.calls)
    }

    @Test
    fun aLoggedInAccountIsRefreshedWhileProgressIsShown() = runTest {
        val refresher = ScriptedRefresher()
        val job = RefreshJob({ true }, refresher, log)
        var shown = false
        var hidden = false

        val result = job.run(0) {
            shown = true
            try {
                awaitCancellation()
            } finally {
                hidden = true
            }
        }

        assertEquals(RefreshResult.SUCCESS, result)
        assertEquals(1, refresher.calls)
        assertTrue(shown)
        assertTrue(hidden)
    }

    @Test
    fun anEngineThatCannotStartFailsWithoutRetrying() = runTest {
        val refresher = ScriptedRefresher()
        val job = RefreshJob({ throw EngineUnavailableException("models") }, refresher, log)

        assertEquals(RefreshResult.FAILURE, job.run(0) { })
        assertEquals(0, refresher.calls)
        assertTrue(log.has("warn refresh: engine unavailable"))
    }

    @Test
    fun aFailedStatusIsRetriedTwice() = runTest {
        val job = RefreshJob({ throw IOException("database locked") }, ScriptedRefresher(), log)

        assertEquals(
            listOf(RefreshResult.RETRY, RefreshResult.RETRY, RefreshResult.FAILURE),
            (0..2).map { job.run(it) { } },
        )
        assertTrue(log.has("warn refresh: status failed"))
    }

    @Test
    fun aFailedRefreshIsRetriedTwice() = runTest {
        val refresher = ScriptedRefresher(IOException("spotify: HTTP 502"))
        val job = RefreshJob({ true }, refresher, log)

        assertEquals(
            listOf(RefreshResult.RETRY, RefreshResult.RETRY, RefreshResult.FAILURE),
            (0..2).map { job.run(it) { } },
        )
        assertEquals(3, refresher.calls)
        assertTrue(log.has("warn refresh: failed"))
        assertFalse(log.has("warn refresh: engine unavailable"))
    }
}
