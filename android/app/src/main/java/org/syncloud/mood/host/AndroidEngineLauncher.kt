package org.syncloud.mood.host

import kotlinx.coroutines.CoroutineScope
import org.syncloud.mood.analysis.PreviewAnalyzer
import org.syncloud.mood.engine.EngineFactory
import org.syncloud.mood.engine.MoodEngine
import java.io.File

class AndroidEngineLauncher(
    private val analyzer: PreviewAnalyzer,
    private val engines: EngineFactory,
    private val scope: CoroutineScope,
) : EngineLauncher {

    override suspend fun launch(dataDir: File, clientId: String): MoodEngine {
        try {
            analyzer.load()
        } catch (e: Exception) {
            throw IllegalStateException("The analysis models did not load: ${e.message ?: e.javaClass.simpleName}", e)
        } catch (e: LinkageError) {
            throw IllegalStateException("The analysis models did not load: ${e.message ?: e.javaClass.simpleName}", e)
        }
        val db = engines.open(dataDir)
        try {
            return engines.create(db, scope, clientId)
        } catch (e: Throwable) {
            db.close()
            throw e
        }
    }
}
