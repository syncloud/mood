package org.syncloud.mood.engine.cube

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.syncloud.mood.engine.log.EngineLog

class CubeWarmup(private val cube: CubeService, private val scope: CoroutineScope, private val log: EngineLog) {

    fun start() {
        scope.launch {
            try {
                cube.warm()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.warn("cube refresh after run failed", "error", e)
            }
        }
    }
}
