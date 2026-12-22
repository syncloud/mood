package org.syncloud.mood.engine.recommend

object Weights {

    fun compareDescending(a: Double, b: Double): Int = when {
        a > b -> -1
        a < b -> 1
        else -> 0
    }
}
