package org.syncloud.mood.ui

import org.syncloud.mood.engine.EngineStatus
import org.syncloud.mood.engine.recommend.Phase
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus

enum class FirstRun {
    RUNNING,
    FAILED,
    WAITING,
    NONE;

    companion object {
        fun of(host: HostStatus, status: EngineStatus?): FirstRun = when {
            host.stage != HostStage.READY || status == null -> NONE
            !status.spotifyConnected || status.firstRunDone -> NONE
            status.running || status.activity.phase != Phase.IDLE -> RUNNING
            status.lastError.isNotBlank() -> FAILED
            else -> WAITING
        }
    }
}
