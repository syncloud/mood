package org.syncloud.mood.events

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.InvalidRequestException
import java.io.File

class EventQueue(
    private val file: File,
    private val capacity: Int,
    private val io: CoroutineDispatcher,
    private val log: EngineLog,
    private val deliver: suspend (List<Event>) -> Unit,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val flushing = Mutex()
    private val pending = MutableStateFlow(0)
    private val failure = MutableStateFlow("")

    val pendingCount: StateFlow<Int> = pending.asStateFlow()
    val lastError: StateFlow<String> = failure.asStateFlow()

    suspend fun load() {
        mutex.withLock { pending.value = read().size }
    }

    suspend fun add(event: Event) {
        mutex.withLock {
            withContext(io) {
                file.appendText(json.encodeToString(Event.serializer(), event) + "\n")
            }
            val count = pending.value + 1
            pending.value = if (count > capacity) trim() else count
        }
    }

    suspend fun flush(): Boolean = flushing.withLock {
        var batch = mutex.withLock { read() }.take(BATCH_SIZE)
        while (batch.isNotEmpty()) {
            val handled = when (send(batch)) {
                Delivery.DELIVERED -> batch.size
                Delivery.REJECTED -> isolate(batch)
                Delivery.FAILED -> 0
            }
            if (handled == 0) return@withLock false
            val complete = handled == batch.size
            batch = mutex.withLock { remove(handled) }.take(BATCH_SIZE)
            if (!complete) return@withLock false
        }
        true
    }

    private suspend fun isolate(batch: List<Event>): Int {
        var handled = 0
        for (event in batch) {
            when (send(listOf(event))) {
                Delivery.FAILED -> return handled
                Delivery.REJECTED -> log.warn("events: the engine rejected an event, dropping it", "uri", event.uri, "kind", event.kind, "at", event.at)
                Delivery.DELIVERED -> Unit
            }
            handled++
        }
        return handled
    }

    private suspend fun remove(count: Int): List<Event> {
        val remaining = read().drop(count)
        write(remaining)
        pending.value = remaining.size
        return remaining
    }

    private suspend fun trim(): Int {
        val events = read()
        val kept = events.takeLast(capacity - capacity / TRIM_FRACTION)
        write(kept)
        log.warn("events: the queue is full, dropped the oldest events", "dropped", events.size - kept.size, "kept", kept.size)
        return kept.size
    }

    private suspend fun send(batch: List<Event>): Delivery =
        try {
            deliver(batch)
            failure.value = ""
            Delivery.DELIVERED
        } catch (e: CancellationException) {
            throw e
        } catch (e: InvalidRequestException) {
            Delivery.REJECTED
        } catch (e: Exception) {
            failure.value = e.message ?: e.javaClass.simpleName
            log.warn("events: delivery failed, keeping them for the next flush", "events", batch.size, "error", e)
            Delivery.FAILED
        }

    private suspend fun read(): List<Event> {
        val lines = withContext(io) { if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList() }
        val events = lines.mapNotNull(::decode)
        if (events.size < lines.size) {
            log.warn("events: dropped unreadable lines from the queue", "dropped", lines.size - events.size)
            write(events)
        }
        return events
    }

    private fun decode(line: String): Event? =
        try {
            json.decodeFromString(Event.serializer(), line)
        } catch (e: IllegalArgumentException) {
            null
        }

    private suspend fun write(events: List<Event>) = withContext(io) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(events.joinToString("") { json.encodeToString(Event.serializer(), it) + "\n" })
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
    }

    private companion object {
        const val BATCH_SIZE = 100
        const val TRIM_FRACTION = 5
    }
}
