package org.syncloud.mood.analysis

import kotlin.math.PI
import kotlin.math.sin

class SyntheticSignal(private val rate: Int, private val seed: Long) {

    fun generate(samples: Int): FloatArray {
        var state = seed
        return FloatArray(samples) { i ->
            state = state * 6364136223846793005L + 1442695040888963407L
            val noise = (state ushr 11).toDouble() / 9007199254740992.0 * 2.0 - 1.0
            val t = i.toDouble() / rate
            (0.25 * sin(2.0 * PI * 440.0 * t) + 0.2 * sin(2.0 * PI * (100.0 * t + 1500.0 * t * t)) + 0.1 * noise).toFloat()
        }
    }
}
