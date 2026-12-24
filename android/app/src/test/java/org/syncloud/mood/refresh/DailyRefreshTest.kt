package org.syncloud.mood.refresh

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus

@OptIn(ExperimentalCoroutinesApi::class)
class DailyRefreshTest {

    private val status = MutableStateFlow(HostStatus(HostStage.STARTING))
    private val scheduler = RecordingScheduler()

    @Test
    fun aStartedEngineSchedulesTheDailyRefresh() = runTest {
        val sync = launch { DailyRefresh(status, scheduler).sync() }
        runCurrent()
        assertEquals(0, scheduler.daily + scheduler.cancelled)

        status.value = HostStatus(HostStage.READY)
        runCurrent()

        assertEquals(1, scheduler.daily)
        assertEquals(0, scheduler.cancelled)
        assertTrue(sync.isCompleted)
    }

    @Test
    fun anEngineThatFailedToStartCancelsIt() = runTest {
        val sync = launch { DailyRefresh(status, scheduler).sync() }

        status.value = HostStatus(HostStage.FAILED, "models")
        runCurrent()

        assertEquals(0, scheduler.daily)
        assertEquals(1, scheduler.cancelled)
        assertTrue(sync.isCompleted)
    }
}
