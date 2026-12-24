package org.syncloud.mood.engine.throttle

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

class Throttle(
    private val interval: Duration,
    private val clock: () -> Long,
    private val sleep: suspend (Duration) -> Unit = { delay(it) },
) {

    private val lock = Any()
    private var next: Long? = null

    suspend fun await() {
        val now = clock()
        val start: Long
        synchronized(lock) {
            val due = next
            start = if (due == null || due - now < 0) now else due
            next = start + interval.inWholeNanoseconds
        }
        val wait = start - now
        if (wait <= 0) {
            currentCoroutineContext().ensureActive()
            return
        }
        sleep(wait.nanoseconds)
    }
}
