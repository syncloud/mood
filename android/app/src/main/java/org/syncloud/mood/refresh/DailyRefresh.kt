package org.syncloud.mood.refresh

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus

class DailyRefresh(private val host: StateFlow<HostStatus>, private val scheduler: RefreshScheduler) {

    suspend fun sync() {
        val started = host.first { it.stage != HostStage.STARTING }
        if (started.stage == HostStage.READY) scheduler.scheduleDaily() else scheduler.cancelDaily()
    }
}
