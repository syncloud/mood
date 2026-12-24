package org.syncloud.mood.catalogue.sound

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

class Saw(private val sampleRate: Int) {

    fun play(out: FloatArray, start: Int, midi: Int, length: Int, gain: Double, patch: SawPatch) {
        if (start < 0 || start >= out.size) return
        val base = Harmony.frequency(midi)
        val steps = DoubleArray(patch.voices) { v ->
            val spread = if (patch.voices == 1) 0.0 else (v.toDouble() / (patch.voices - 1) - 0.5) * 2 * patch.detuneCents
            base * 2.0.pow(spread / 1200) / sampleRate
        }
        val phases = DoubleArray(patch.voices) { it * 0.37 % 1.0 }
        val attack = (patch.attackSeconds * sampleRate).coerceAtLeast(1.0)
        val release = (patch.releaseSeconds * sampleRate).coerceAtLeast(1.0).coerceAtMost(length / 2.0)
        val sweepStep = exp(-1.0 / (patch.sweepSeconds * sampleRate))
        val damping = 1.0 / patch.resonance
        var sweep = patch.sweep
        var low = 0.0
        var band = 0.0
        var f = 0.0
        for (n in 0 until minOf(length, out.size - start)) {
            if (n % FILTER_UPDATE == 0) {
                val cutoff = (patch.cutoff + sweep).coerceIn(MIN_CUTOFF, MAX_CUTOFF)
                f = 2 * sin(PI * cutoff / sampleRate)
            }
            var source = 0.0
            for (v in phases.indices) {
                phases[v] += steps[v]
                if (phases[v] >= 1.0) phases[v] -= 1.0
                source += if (patch.square) (if (phases[v] < 0.5) 1.0 else -1.0) else 2 * phases[v] - 1
            }
            source /= patch.voices
            val high = source - low - damping * band
            band += f * high
            low += f * band
            var v = low
            if (patch.drive > 0) v = tanh(v * (1 + patch.drive)) / tanh(1 + patch.drive)
            val rise = if (n < attack) n / attack else 1.0
            val tail = if (n > length - release) (length - n) / release else 1.0
            out[start + n] += (v * gain * rise * tail).toFloat()
            sweep *= sweepStep
        }
    }

    private companion object {
        const val FILTER_UPDATE = 16
        const val MIN_CUTOFF = 40.0
        const val MAX_CUTOFF = 6_000.0
    }
}
