package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.random.Pcg
import org.syncloud.mood.engine.vector.Cosine
import org.syncloud.mood.engine.vector.KMeans

class Taste(val positives: List<FloatArray>, val negatives: List<FloatArray>) {

    fun empty(): Boolean = positives.isEmpty()

    fun audio(vector: FloatArray): Double = Cosine.max(vector, positives) - NEGATIVE_WEIGHT * Cosine.max(vector, negatives)

    companion object {
        private const val NEGATIVE_WEIGHT = 0.5
        private const val MAX_NEGATIVES = 32
        private const val KMEANS_ITERATIONS = 25

        fun build(positives: List<FloatArray>, negatives: List<FloatArray>, rng: Pcg): Taste {
            val clusters = if (positives.isNotEmpty()) {
                KMeans.run(positives, KMeans.clusterCount(positives.size), KMEANS_ITERATIONS, rng)
            } else {
                emptyList()
            }
            val negativeClusters = if (negatives.size > MAX_NEGATIVES) {
                KMeans.run(negatives, 8, KMEANS_ITERATIONS, rng)
            } else {
                negatives
            }
            return Taste(clusters, negativeClusters)
        }
    }
}
