package org.syncloud.mood.engine

import org.syncloud.mood.engine.recommend.Activity

data class EngineStatus(
    val spotifyConnected: Boolean = false,
    val running: Boolean = false,
    val lastError: String = "",
    val activity: Activity = Activity(),
    val firstRunDone: Boolean = false,
)
