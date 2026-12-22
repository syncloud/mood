package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.random.Pcg
import kotlin.math.ln

object Sampling {

    fun <T> weighted(items: List<T>, weight: (T) -> Double, n: Int, rng: Pcg): List<T> {
        if (n >= items.size) return items.toList()
        val keys = DoubleArray(items.size)
        for ((i, item) in items.withIndex()) {
            var w = weight(item)
            if (w <= 0) w = 1e-6
            keys[i] = ln(rng.float64() + 1e-12) / w
        }
        val index = items.indices.sortedWith { a, b -> Weights.compareDescending(keys[a], keys[b]) }
        return index.take(n).map { items[it] }
    }
}
