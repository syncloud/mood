package org.syncloud.mood.engine.cube

object FloatOrder {

    fun compare(a: Double, b: Double): Int {
        val aNaN = a.isNaN()
        val bNaN = b.isNaN()
        return when {
            aNaN && bNaN -> 0
            aNaN -> -1
            bNaN -> 1
            a < b -> -1
            a > b -> 1
            else -> 0
        }
    }
}
