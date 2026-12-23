package org.syncloud.mood.analysis

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln

class MelFilterBank(private val bands: Int, fftSize: Int, sampleRate: Float) {

    val starts = IntArray(bands)
    val weights: Array<FloatArray>

    init {
        val bins = fftSize / 2 + 1
        val edges = edges(sampleRate / 2f)
        val scale = ((sampleRate / 2.0) / (bins - 1)).toFloat()
        weights = Array(bands) { i ->
            val low = edges[i]
            val center = edges[i + 1]
            val high = edges[i + 2]
            val rise = center - low
            val fall = high - center
            val begin = ceil(low / scale).toInt()
            val end = floor(high / scale).toInt()
            require(end < bins) { "mel band above Nyquist" }
            val area = ((rise + fall) / 2.0).toFloat()
            starts[i] = begin
            FloatArray(end - begin + 1) { k ->
                val frequency = (begin + k) * scale
                val weight = if (frequency < center) (frequency - low) / rise else (high - frequency) / fall
                weight / area
            }
        }
    }

    fun apply(magnitude: FloatArray, out: FloatArray) {
        for (i in 0 until bands) {
            val w = weights[i]
            val start = starts[i]
            var sum = 0f
            for (k in w.indices) {
                val m = magnitude[start + k]
                sum += (m * m) * w[k]
            }
            out[i] = sum
        }
    }

    private fun edges(highHz: Float): FloatArray {
        val low = hzToMel(0f)
        val high = hzToMel(highHz)
        val increment = (high - low) / (bands + 1)
        var mel = low
        return FloatArray(bands + 2) {
            val hz = melToHz(mel)
            mel += increment
            hz
        }
    }

    private fun hzToMel(hz: Float): Float =
        if (hz < MIN_LOG_HZ) hz * LIN_SLOPE else MIN_LOG_MEL + ln(hz / MIN_LOG_HZ) / LOG_STEP

    private fun melToHz(mel: Float): Float =
        if (mel < MIN_LOG_MEL) mel / LIN_SLOPE else MIN_LOG_HZ * exp((mel - MIN_LOG_MEL) * LOG_STEP)

    private companion object {
        const val MIN_LOG_HZ = 1000f
        val LIN_SLOPE = (3 / 200.0).toFloat()
        val MIN_LOG_MEL = MIN_LOG_HZ * LIN_SLOPE
        val LOG_STEP = (ln(6.4) / 27.0).toFloat()
    }
}
