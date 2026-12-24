package org.syncloud.mood.catalogue.sound

import java.util.Random
import kotlin.math.roundToInt

class Pluck(private val sampleRate: Int, private val random: Random) {

    fun play(out: FloatArray, start: Int, midi: Int, length: Int, gain: Double, brightness: Double, sustain: Double = 0.992) {
        if (start < 0 || start >= out.size) return
        val period = (sampleRate / Harmony.frequency(midi)).roundToInt().coerceAtLeast(2)
        val line = DoubleArray(period) { random.nextDouble() * 2 - 1 }
        repeat(((1 - brightness) * SMOOTHING_PASSES).roundToInt()) {
            for (i in line.indices) line[i] = 0.5 * (line[i] + line[(i + 1) % period])
        }
        val fade = minOf(length / 2, (sampleRate * FADE_SECONDS).toInt()).coerceAtLeast(1)
        var index = 0
        for (n in 0 until minOf(length, out.size - start)) {
            val current = line[index]
            val next = line[if (index + 1 == period) 0 else index + 1]
            line[index] = sustain * 0.5 * (current + next)
            index = if (index + 1 == period) 0 else index + 1
            val tail = if (n > length - fade) (length - n).toDouble() / fade else 1.0
            out[start + n] += (current * gain * tail).toFloat()
        }
    }

    private companion object {
        const val SMOOTHING_PASSES = 4
        const val FADE_SECONDS = 0.03
    }
}
