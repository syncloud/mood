package org.syncloud.mood.host

import org.syncloud.mood.engine.MoodEngine
import java.io.File

fun interface EngineLauncher {
    suspend fun launch(dataDir: File, clientId: String): MoodEngine
}
