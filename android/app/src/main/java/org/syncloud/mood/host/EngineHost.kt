package org.syncloud.mood.host

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.syncloud.mood.engine.MoodEngine
import java.io.File

class EngineHost(
    private val dataDir: File,
    private val launcher: EngineLauncher,
    private val clientId: () -> String,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
) {

    private val lock = Mutex()
    private val state = MutableStateFlow(HostStatus(HostStage.STARTING))

    @Volatile
    private var engine: MoodEngine? = null

    val status: StateFlow<HostStatus> = state.asStateFlow()

    fun start(): Job = scope.launch(io) { lock.withLock { open() } }

    suspend fun await(): MoodEngine {
        state.first { it.stage != HostStage.STARTING }
        return current()
    }

    fun current(): MoodEngine =
        engine ?: throw EngineUnavailableException(state.value.error.ifBlank { "Still starting, try again in a moment" })

    private suspend fun open() {
        state.value = HostStatus(HostStage.STARTING)
        try {
            engine = launcher.launch(dataDir, clientId())
            state.value = HostStatus(HostStage.READY)
        } catch (e: Exception) {
            fail(e)
        } catch (e: LinkageError) {
            fail(e)
        }
    }

    private fun fail(error: Throwable) {
        engine = null
        state.value = HostStatus(HostStage.FAILED, error.message ?: error.javaClass.simpleName)
    }
}
