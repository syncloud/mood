package org.syncloud.mood.catalogue.sound

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class Keys(private val sampleRate: Int) {

    fun play(out: FloatArray, start: Int, midi: Int, length: Int, gain: Double, ratio: Double, index: Double, decay: Double) {
        if (start < 0 || start >= out.size) return
        val step = 2 * PI * Harmony.frequency(midi) / sampleRate
        val attack = sampleRate * ATTACK_SECONDS
        val envelopeStep = exp(-1.0 / (decay * sampleRate))
        val modulationStep = exp(-1.0 / (decay * MODULATION_DECAY * sampleRate))
        val fade = minOf(length / 2, (sampleRate * FADE_SECONDS).toInt()).coerceAtLeast(1)
        var envelope = 1.0
        var modulation = index
        for (n in 0 until minOf(length, out.size - start)) {
            val phase = step * n
            val v = sin(phase + modulation * sin(phase * ratio))
            val rise = if (n < attack) n / attack else 1.0
            val tail = if (n > length - fade) (length - n).toDouble() / fade else 1.0
            out[start + n] += (v * gain * envelope * rise * tail).toFloat()
            envelope *= envelopeStep
            modulation *= modulationStep
        }
    }

    private companion object {
        const val ATTACK_SECONDS = 0.004
        const val MODULATION_DECAY = 0.35
        const val FADE_SECONDS = 0.04
    }
}
