package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class HannWindowTest {

    @Test
    fun matchesEssentiaSymmetricHann() {
        val expected = Fixtures.load("hann.json", HannFixture.serializer()).values
        val window = HannWindow(512).values
        assertEquals(expected.size, window.size)
        expected.forEachIndexed { i, value -> assertEquals("coefficient $i", value, window[i], 1e-7f) }
    }

    @Test
    fun isSymmetricWithZeroEnds() {
        val window = HannWindow(512).values
        assertEquals(0f, window[0], 0f)
        assertEquals(0f, window[511], 1e-7f)
        for (i in 0 until 256) assertEquals("pair $i", window[i], window[511 - i], 1e-7f)
    }
}
