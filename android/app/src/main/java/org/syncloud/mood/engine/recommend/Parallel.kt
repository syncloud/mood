package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

object Parallel {

    suspend fun forEach(n: Int, workers: Int, block: suspend (Int) -> Unit) {
        if (n == 0) return
        coroutineScope {
            val jobs = Channel<Int>()
            repeat(maxOf(1, minOf(workers, n))) {
                launch {
                    for (i in jobs) block(i)
                }
            }
            for (i in 0 until n) {
                ensureActive()
                jobs.send(i)
            }
            jobs.close()
        }
    }
}
