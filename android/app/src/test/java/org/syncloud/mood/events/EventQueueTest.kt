package org.syncloud.mood.events

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.model.InvalidRequestException
import org.syncloud.mood.log.MemoryLog
import java.io.File
import java.io.IOException

class EventQueueTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val log = MemoryLog()

    private fun event(i: Int) = Event("spotify:track:$i", "Song $i", "Artist", EventKind.PLAY, 0, 200_000, "2026-12-22T09:00:00Z")

    private fun file() = File(folder.root, "events.jsonl")

    private fun queue(capacity: Int = 1_000, deliver: suspend (List<Event>) -> Unit) =
        EventQueue(file(), capacity, Dispatchers.Unconfined, log, deliver)

    @Test
    fun flushDeliversQueuedEventsAndEmptiesTheQueue() = runBlocking {
        val delivered = mutableListOf<List<Event>>()
        val queue = queue { delivered += it }
        queue.add(event(1))
        queue.add(event(2))

        assertTrue(queue.flush())

        assertEquals(listOf(listOf(event(1), event(2))), delivered)
        assertEquals(0, queue.pendingCount.value)
        assertEquals("", file().readText())
    }

    @Test
    fun aFailedDeliveryKeepsTheEventsForTheNextFlush() = runBlocking {
        var online = false
        val delivered = mutableListOf<Event>()
        val queue = queue {
            if (!online) throw IOException("offline")
            delivered += it
        }
        queue.add(event(1))

        assertFalse(queue.flush())
        assertEquals(1, queue.pendingCount.value)
        assertEquals("offline", queue.lastError.value)
        assertTrue(log.has("warn events: delivery failed, keeping them for the next flush"))

        online = true
        assertTrue(queue.flush())
        assertEquals(listOf(event(1)), delivered)
        assertEquals(0, queue.pendingCount.value)
        assertEquals("", queue.lastError.value)
    }

    @Test
    fun manyEventsAreDeliveredInBatches() = runBlocking {
        val batches = mutableListOf<Int>()
        val queue = queue { batches += it.size }
        repeat(150) { queue.add(event(it)) }

        assertTrue(queue.flush())

        assertEquals(listOf(100, 50), batches)
        assertEquals(0, queue.pendingCount.value)
    }

    @Test
    fun eventsLeftByAnEarlierRunAreLoadedAndDelivered() = runBlocking {
        queue { throw IOException("offline") }.add(event(1))
        val delivered = mutableListOf<Event>()
        val queue = queue { delivered += it }

        queue.load()
        assertEquals(1, queue.pendingCount.value)

        assertTrue(queue.flush())
        assertEquals(listOf(event(1)), delivered)
    }

    @Test
    fun unreadableLinesAreLoggedAndDropped() = runBlocking {
        queue { }.add(event(1))
        file().appendText("not json\n")
        file().appendText(Json.encodeToString(Event.serializer(), event(2)).replace("\"play\"", "\"shrug\"") + "\n")
        val queue = queue { }

        queue.load()

        assertEquals(1, queue.pendingCount.value)
        assertTrue(log.has("warn events: dropped unreadable lines from the queue"))
        assertEquals(1, file().readLines().count { it.isNotBlank() })
    }

    @Test
    fun addingAppendsWithoutReadingTheQueueBack() = runBlocking {
        file().writeText("not json\n")
        val queue = queue { }

        queue.add(event(1))

        assertEquals(1, queue.pendingCount.value)
        assertFalse(log.has("warn events: dropped unreadable lines from the queue"))
    }

    @Test
    fun aRejectedEventIsDroppedAndTheRestOfItsBatchDelivered() = runBlocking {
        val bad = event(2).copy(uri = "spotify:episode:2")
        val delivered = mutableListOf<Event>()
        val queue = queue { batch ->
            if (bad in batch) throw InvalidRequestException("event 0 uri must be a spotify:track: uri")
            delivered += batch
        }
        queue.add(event(1))
        queue.add(bad)
        queue.add(event(3))

        assertTrue(queue.flush())

        assertEquals(listOf(event(1), event(3)), delivered)
        assertEquals(0, queue.pendingCount.value)
        assertTrue(log.has("warn events: the engine rejected an event, dropping it"))
    }

    @Test
    fun aFailureWhileIsolatingARejectedBatchKeepsWhatIsLeft() = runBlocking {
        val bad = event(2).copy(uri = "spotify:episode:2")
        val delivered = mutableListOf<Event>()
        val queue = queue { batch ->
            if (bad in batch) throw InvalidRequestException("event 0 uri must be a spotify:track: uri")
            if (event(3) in batch) throw IOException("offline")
            delivered += batch
        }
        queue.add(event(1))
        queue.add(bad)
        queue.add(event(3))

        assertFalse(queue.flush())

        assertEquals(listOf(event(1)), delivered)
        assertEquals(1, queue.pendingCount.value)
        assertEquals(1, file().readLines().count { it.isNotBlank() })
    }

    @Test
    fun aFullQueueDropsTheOldestEvents() = runBlocking {
        val delivered = mutableListOf<Event>()
        val queue = queue(capacity = 10) { delivered += it }

        repeat(11) { queue.add(event(it)) }

        assertEquals(8, queue.pendingCount.value)
        assertTrue(log.has("warn events: the queue is full, dropped the oldest events"))
        assertTrue(queue.flush())
        assertEquals((3..10).map(::event), delivered)
    }
}
