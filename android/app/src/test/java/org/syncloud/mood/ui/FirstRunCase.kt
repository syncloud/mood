package org.syncloud.mood.ui

import org.syncloud.mood.engine.EngineStatus
import org.syncloud.mood.host.HostStatus

data class FirstRunCase(
    val name: String,
    val host: HostStatus,
    val status: EngineStatus?,
    val expected: FirstRun,
)
