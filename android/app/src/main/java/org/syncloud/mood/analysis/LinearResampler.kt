package org.syncloud.mood.analysis

import kotlin.math.round

class LinearResampler(private val inputRate: Int, private val outputRate: Int) {

    private val step = 1.0 / (outputRate.toFloat() / inputRate.toFloat()).toDouble()

    fun resample(input: FloatArray): FloatArray {
        if (inputRate == outputRate) return input.copyOf()
        val count = input.size
        if (count < 2) return FloatArray(0)
        val out = FloatArray((count / step).toInt() + 3)
        var produced = 0
        val last = input[0].toDouble()
        var index = 0.0
        var used = 0
        while (index < 1.0 && used + 1.0 + index < count) {
            out[produced++] = (last + index * (input[0].toDouble() - last)).toFloat()
            index += step
        }
        var rem = fmodOne(index)
        used += round(index - rem).toInt()
        index = rem
        while (used + index < count) {
            val previous = input[used - 1].toDouble()
            out[produced++] = (previous + index * (input[used].toDouble() - previous)).toFloat()
            index += step
            rem = fmodOne(index)
            used += round(index - rem).toInt()
            index = rem
        }
        return out.copyOf(produced)
    }

    private fun fmodOne(x: Double): Double {
        val r = x - round(x)
        return if (r < 0.0) r + 1.0 else r
    }
}
