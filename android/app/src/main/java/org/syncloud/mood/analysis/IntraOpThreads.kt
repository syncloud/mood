package org.syncloud.mood.analysis

object IntraOpThreads {

    fun count(cores: Int, concurrency: Int): Int = (cores - concurrency + 1).coerceIn(1, maxOf(1, cores))
}
