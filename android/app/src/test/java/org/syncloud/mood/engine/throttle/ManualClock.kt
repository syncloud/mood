package org.syncloud.mood.engine.throttle

import kotlin.time.Duration

class ManualClock {

    var nanos: Long = 0
    val sleeps = mutableListOf<Duration>()

    fun read(): Long = nanos

    suspend fun sleep(duration: Duration) {
        sleeps += duration
    }
}
