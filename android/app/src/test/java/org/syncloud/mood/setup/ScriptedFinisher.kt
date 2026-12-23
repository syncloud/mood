package org.syncloud.mood.setup

import kotlinx.coroutines.CompletableDeferred

class ScriptedFinisher(
    private val connected: Boolean = true,
    private val failure: Exception? = null,
    private val held: Boolean = false,
) : LoginFinisher {

    private val gate = CompletableDeferred<Unit>()

    val calls = mutableListOf<String>()

    override suspend fun finish(code: String, state: String): Boolean {
        calls += "$code $state"
        if (held) gate.await()
        failure?.let { throw it }
        return connected
    }

    fun release() {
        gate.complete(Unit)
    }
}
