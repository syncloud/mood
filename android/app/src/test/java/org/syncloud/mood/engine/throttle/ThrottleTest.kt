package org.syncloud.mood.engine.throttle

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class ThrottleTest {

    private val clock = ManualClock()
    private val throttle = Throttle(100.milliseconds, clock::read, clock::sleep)

    @Test
    fun theFirstCallGoesStraightThrough() = runBlocking {
        throttle.await()

        assertEquals(emptyList<Duration>(), clock.sleeps)
    }

    @Test
    fun callsInTheSameInstantQueueOneIntervalApart() = runBlocking {
        repeat(3) { throttle.await() }

        assertEquals(listOf(100.milliseconds, 200.milliseconds), clock.sleeps)
    }

    @Test
    fun aCallAfterTheIntervalHasPassedDoesNotWait() = runBlocking {
        throttle.await()
        clock.nanos = 250.milliseconds.inWholeNanoseconds

        throttle.await()

        assertEquals(emptyList<Duration>(), clock.sleeps)
    }

    @Test
    fun aCallInsideTheIntervalWaitsOnlyForTheRest() = runBlocking {
        throttle.await()
        clock.nanos = 30.milliseconds.inWholeNanoseconds

        throttle.await()

        assertEquals(listOf(70.milliseconds), clock.sleeps)
    }
}
