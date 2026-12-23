package org.syncloud.mood.ui

import org.syncloud.mood.engine.MoodEngine
import org.syncloud.mood.host.EngineLauncher
import java.io.File

class FailingLauncher(private val message: String) : EngineLauncher {

    override suspend fun launch(dataDir: File, clientId: String): MoodEngine = throw IllegalStateException(message)
}
