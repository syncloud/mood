package org.syncloud.mood.engine.vector

import kotlin.math.sqrt

object Cosine {

    fun of(a: FloatArray, b: FloatArray): Double {
        if (a.isEmpty() || a.size != b.size) return 0.0
        var dot = 0.0
        var na = 0.0
        var nb = 0.0
        for (i in a.indices) {
            val x = a[i].toDouble()
            val y = b[i].toDouble()
            dot += x * y
            na += x * x
            nb += y * y
        }
        if (na == 0.0 || nb == 0.0) return 0.0
        return dot / (sqrt(na) * sqrt(nb))
    }

    fun max(vector: FloatArray, set: List<FloatArray>): Double {
        if (set.isEmpty()) return 0.0
        var best = Double.NEGATIVE_INFINITY
        for (c in set) {
            val s = of(vector, c)
            if (s > best) best = s
        }
        return best
    }
}
