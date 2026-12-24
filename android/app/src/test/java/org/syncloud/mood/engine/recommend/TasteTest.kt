package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.random.Pcg

class TasteTest {

    @Test
    fun audioSubtractsNegatives() {
        val positives = listOf(floatArrayOf(1f, 0f))
        val near = Taste(positives, listOf(floatArrayOf(0.9f, 0.1f))).audio(floatArrayOf(0.9f, 0.1f))
        val clean = Taste(positives, emptyList()).audio(floatArrayOf(0.9f, 0.1f))
        assertTrue("negatives should lower the score: $near >= $clean", near < clean)
    }

    @Test
    fun buildClusters() {
        val rng = Pcg(1uL, 1uL)
        val positives = mutableListOf<FloatArray>()
        repeat(40) {
            positives += floatArrayOf(1f, 0f)
            positives += floatArrayOf(0f, 1f)
        }

        val taste = Taste.build(positives, emptyList(), rng)

        assertTrue("clusters ${taste.positives.size}", taste.positives.size >= 2)
        assertTrue("both styles should be represented", taste.audio(floatArrayOf(1f, 0f)) >= 0.99 && taste.audio(floatArrayOf(0f, 1f)) >= 0.99)
    }
}
