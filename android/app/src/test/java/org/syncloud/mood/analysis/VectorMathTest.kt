package org.syncloud.mood.analysis

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class VectorMathTest {

    @Test
    fun meanOfRows() {
        val rows = floatArrayOf(1f, 2f, 3f, 3f, 4f, 5f)
        assertArrayEquals(floatArrayOf(2f, 3f, 4f), VectorMath.meanRows(rows, 2, 3), 0f)
    }

    @Test
    fun normalizeGivesUnitLength() {
        assertArrayEquals(floatArrayOf(0.6f, 0.8f), VectorMath.normalize(floatArrayOf(3f, 4f)), 1e-7f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun normalizeRefusesSilence() {
        VectorMath.normalize(floatArrayOf(0f, 0f))
    }

    @Test
    fun scaledHasTheRequestedLength() {
        val scaled = VectorMath.scaled(floatArrayOf(3f, 4f), 3.04f)
        assertEquals(3.04, VectorMath.norm(scaled), 1e-6)
        assertArrayEquals(floatArrayOf(0.6f * 3.04f, 0.8f * 3.04f), scaled, 1e-6f)
    }
}
