package org.syncloud.mood.refresh

import kotlinx.coroutines.delay

class ScriptedRefresher(private val failure: Exception? = null) : Refresher {

    var calls = 0
        private set

    override suspend fun refresh() {
        calls++
        delay(RUN_MS)
        failure?.let { throw it }
    }

    private companion object {
        const val RUN_MS = 1_000L
    }
}
