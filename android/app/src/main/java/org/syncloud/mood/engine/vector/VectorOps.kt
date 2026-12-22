package org.syncloud.mood.engine.vector

import kotlin.math.sqrt

object VectorOps {

    fun normalize(vector: FloatArray): FloatArray {
        var sum = 0.0
        for (x in vector) sum += x.toDouble() * x.toDouble()
        val out = FloatArray(vector.size)
        if (sum == 0.0) return out
        val norm = sqrt(sum)
        for (i in vector.indices) out[i] = (vector[i].toDouble() / norm).toFloat()
        return out
    }

    fun mean(points: List<FloatArray>): FloatArray {
        if (points.isEmpty()) return FloatArray(0)
        val sum = DoubleArray(points[0].size)
        for (p in points) {
            for (i in p.indices) sum[i] += p[i].toDouble()
        }
        return FloatArray(sum.size) { (sum[it] / points.size.toDouble()).toFloat() }
    }
}
