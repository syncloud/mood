package org.syncloud.mood.analysis

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class RealFft(private val size: Int) {

    private val cosines = DoubleArray(size / 2) { cos(2.0 * PI * it / size) }
    private val sines = DoubleArray(size / 2) { -sin(2.0 * PI * it / size) }
    private val reversed = IntArray(size)
    private val re = DoubleArray(size)
    private val im = DoubleArray(size)

    init {
        require(size >= 2 && size and (size - 1) == 0) { "FFT size must be a power of two" }
        val bits = Integer.numberOfTrailingZeros(size)
        for (i in 0 until size) {
            reversed[i] = Integer.reverse(i) ushr (32 - bits)
        }
    }

    fun magnitude(frame: FloatArray, out: FloatArray) {
        for (i in 0 until size) {
            re[reversed[i]] = frame[i].toDouble()
            im[reversed[i]] = 0.0
        }
        var length = 2
        while (length <= size) {
            val half = length / 2
            val stride = size / length
            var start = 0
            while (start < size) {
                for (k in 0 until half) {
                    val wr = cosines[k * stride]
                    val wi = sines[k * stride]
                    val a = start + k
                    val b = a + half
                    val tr = wr * re[b] - wi * im[b]
                    val ti = wr * im[b] + wi * re[b]
                    re[b] = re[a] - tr
                    im[b] = im[a] - ti
                    re[a] += tr
                    im[a] += ti
                }
                start += length
            }
            length *= 2
        }
        for (k in 0..size / 2) {
            out[k] = sqrt(re[k] * re[k] + im[k] * im[k]).toFloat()
        }
    }
}
