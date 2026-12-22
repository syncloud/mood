package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.random.Pcg

class SamplingTest {

    @Test
    fun weightedSampleFavoursHeavyItems() {
        val rng = Pcg(7uL, 7uL)
        val items = listOf(Seed(uri = "heavy", weight = 100.0), Seed(uri = "light1", weight = 0.01), Seed(uri = "light2", weight = 0.01))
        var hits = 0
        repeat(200) {
            val out = Sampling.weighted(items, { it.weight }, 1, rng)
            if (out[0].uri == "heavy") hits++
        }
        assertTrue("heavy picked $hits/200", hits >= 190)
        assertEquals(3, Sampling.weighted(items, { it.weight }, 10, rng).size)
    }
}
