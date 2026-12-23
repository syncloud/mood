package org.syncloud.mood.host

import org.syncloud.mood.engine.MoodEngine
import java.io.File

class RecordingLauncher(private val outcome: suspend (File, String) -> MoodEngine) : EngineLauncher {

    val launches = mutableListOf<String>()

    override suspend fun launch(dataDir: File, clientId: String): MoodEngine {
        launches += clientId
        return outcome(dataDir, clientId)
    }
}
