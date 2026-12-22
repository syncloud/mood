package org.syncloud.mood.analysis

import kotlin.math.sqrt

object VectorMath {

    fun meanRows(rows: FloatArray, count: Int, width: Int): FloatArray {
        require(count > 0 && rows.size == count * width) { "expected $count rows of $width values" }
        val sums = DoubleArray(width)
        for (r in 0 until count) {
            val offset = r * width
            for (c in 0 until width) sums[c] += rows[offset + c].toDouble()
        }
        return FloatArray(width) { (sums[it] / count).toFloat() }
    }

    fun norm(v: FloatArray): Double {
        var sum = 0.0
        for (x in v) sum += x.toDouble() * x
        return sqrt(sum)
    }

    fun normalize(v: FloatArray): FloatArray {
        val n = norm(v).toFloat()
        require(n > 0f) { "cannot normalise a zero vector" }
        return FloatArray(v.size) { v[it] / n }
    }

    fun scaled(v: FloatArray, length: Float): FloatArray {
        val n = norm(v).toFloat()
        val safe = if (n == 0f) 1f else n
        return FloatArray(v.size) { v[it] / safe * length }
    }
}
