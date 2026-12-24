package org.syncloud.mood.engine.cube

object Clamp {

    fun unit(value: Double): Double = if (value.isNaN()) 0.0 else Math.max(0.0, Math.min(1.0, value))
}
