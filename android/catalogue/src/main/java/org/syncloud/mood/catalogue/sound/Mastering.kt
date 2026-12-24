package org.syncloud.mood.catalogue.sound

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tanh

class Mastering(private val sampleRate: Int) {

    fun finish(samples: FloatArray, loudnessDb: Double): FloatArray {
        var sum = 0.0
        for (v in samples) sum += v.toDouble() * v
        val rms = sqrt(sum / samples.size).coerceAtLeast(1e-9)
        val gain = 10.0.pow(loudnessDb / 20.0) / rms
        val fadeIn = (sampleRate * FADE_IN_SECONDS).toInt()
        val fadeOut = (sampleRate * FADE_OUT_SECONDS).toInt()
        val out = FloatArray(samples.size)
        var peak = 0.0
        for (n in samples.indices) {
            var v = tanh(samples[n] * gain)
            if (n < fadeIn) v *= n.toDouble() / fadeIn
            if (n >= samples.size - fadeOut) v *= (samples.size - n).toDouble() / fadeOut
            out[n] = v.toFloat()
            peak = maxOf(peak, abs(v))
        }
        if (peak > CEILING) {
            val scale = (CEILING / peak).toFloat()
            for (n in out.indices) out[n] *= scale
        }
        return out
    }

    private companion object {
        const val FADE_IN_SECONDS = 0.02
        const val FADE_OUT_SECONDS = 1.5
        const val CEILING = 0.97
    }
}
