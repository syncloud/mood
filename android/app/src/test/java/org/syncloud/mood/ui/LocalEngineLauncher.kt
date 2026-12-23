package org.syncloud.mood.ui

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import org.syncloud.mood.engine.EngineFactory
import org.syncloud.mood.engine.MoodEngine
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.mood.StubAnalyzer
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.host.EngineLauncher
import java.io.File
import java.time.Instant
import java.util.Collections

class LocalEngineLauncher(private val scope: CoroutineScope, config: Config = Config()) : EngineLauncher {

    private val factory = EngineFactory(config, BundledSQLiteDriver(), StubAnalyzer(), SilentLog, Instant::now)
    private val databases: MutableList<Database> = Collections.synchronizedList(mutableListOf())

    override suspend fun launch(dataDir: File, clientId: String): MoodEngine {
        val db = factory.open(dataDir).also { databases += it }
        return factory.create(db, scope, clientId)
    }

    suspend fun close() {
        val open = synchronized(databases) { databases.toList() }
        open.forEach { it.close() }
    }
}
