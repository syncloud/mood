package org.syncloud.mood.engine.vector

import org.syncloud.mood.engine.random.Pcg
import kotlin.math.sqrt

object KMeans {

    fun clusterCount(n: Int): Int {
        val k = sqrt(n.toDouble() / 2).toInt()
        return maxOf(1, minOf(8, k))
    }

    fun run(points: List<FloatArray>, clusters: Int, iterations: Int, rng: Pcg): List<FloatArray> {
        if (points.isEmpty() || clusters <= 0) return emptyList()
        val k = minOf(clusters, points.size)
        val centroids = seed(points, k, rng)
        val assignment = IntArray(points.size) { -1 }
        repeat(iterations) {
            var changed = false
            for ((i, p) in points.withIndex()) {
                var best = 0
                var bestScore = Double.NEGATIVE_INFINITY
                for ((j, c) in centroids.withIndex()) {
                    val s = Cosine.of(p, c)
                    if (s > bestScore) {
                        best = j
                        bestScore = s
                    }
                }
                if (assignment[i] != best) {
                    assignment[i] = best
                    changed = true
                }
            }
            if (!changed) return centroids
            val members = List(k) { mutableListOf<FloatArray>() }
            for ((i, p) in points.withIndex()) members[assignment[i]].add(p)
            for (j in centroids.indices) {
                if (members[j].isNotEmpty()) centroids[j] = VectorOps.normalize(VectorOps.mean(members[j]))
            }
        }
        return centroids
    }

    private fun seed(points: List<FloatArray>, k: Int, rng: Pcg): MutableList<FloatArray> {
        val centroids = mutableListOf(VectorOps.normalize(points[rng.intN(points.size)]))
        while (centroids.size < k) {
            val weights = DoubleArray(points.size)
            var total = 0.0
            for ((i, p) in points.withIndex()) {
                val d = 1 - Cosine.max(p, centroids)
                weights[i] = d * d
                total += weights[i]
            }
            if (total == 0.0) break
            var target = rng.float64() * total
            var chosen = points.size - 1
            for ((i, w) in weights.withIndex()) {
                target -= w
                if (target <= 0) {
                    chosen = i
                    break
                }
            }
            centroids.add(VectorOps.normalize(points[chosen]))
        }
        return centroids
    }
}
