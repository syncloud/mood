package org.syncloud.mood.catalogue.sound

import kotlin.math.pow
import kotlin.math.sqrt

class Mix(private val length: Int) {

    private val parts = mutableListOf<Part>()

    fun part(levelDb: Double, send: Double): FloatArray {
        val samples = FloatArray(length)
        parts += Part(samples, levelDb, send)
        return samples
    }

    fun render(reverb: Reverb): FloatArray {
        val dry = FloatArray(length)
        val wet = FloatArray(length)
        for (part in parts) {
            val rms = rms(part.samples)
            if (rms <= SILENCE) continue
            val gain = 10.0.pow(part.levelDb / 20.0) / rms
            for (n in 0 until length) {
                val v = part.samples[n] * gain
                dry[n] += (v * (1 - part.send * DRY_DUCK)).toFloat()
                wet[n] += (v * part.send).toFloat()
            }
        }
        val tail = reverb.process(wet)
        for (n in 0 until length) dry[n] += tail[n] * WET_GAIN
        return dry
    }

    private fun rms(samples: FloatArray): Double {
        var sum = 0.0
        for (v in samples) sum += v.toDouble() * v
        return sqrt(sum / samples.size)
    }

    private companion object {
        const val SILENCE = 1e-6
        const val DRY_DUCK = 0.3
        const val WET_GAIN = 1.0f
    }
}
