package org.syncloud.mood.engine.mood

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import org.syncloud.mood.engine.MoodEngine
import org.syncloud.mood.engine.store.Database

class OpenEngine(val engine: MoodEngine, private val db: Database, private val scope: CoroutineScope) {

    suspend fun close() {
        scope.coroutineContext.job.cancelAndJoin()
        db.close()
    }
}
