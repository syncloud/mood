package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeLayoutTest {

    @Test
    fun narrowScreenIsLimitedByTheSideInsets() {
        val fitted = CubeLayout.fit(width = 1220f, height = 2712f, side = 48f, top = 400f, bottom = 450f)

        assertEquals(610f, fitted.centreX, 0.001f)
        assertEquals(562f, fitted.half, 0.001f)
        assertEquals(48f, fitted.left, 0.001f)
        assertTrue(fitted.top >= 400f)
        assertTrue(fitted.bottom <= 2712f - 450f)
    }

    @Test
    fun shortScreenIsLimitedByHeight() {
        val fitted = CubeLayout.fit(width = 2000f, height = 1000f, side = 100f, top = 200f, bottom = 200f)

        assertEquals(300f, fitted.half, 0.001f)
        assertEquals(500f, fitted.centreY, 0.001f)
    }

    @Test
    fun neverNegative() {
        assertEquals(0f, CubeLayout.fit(100f, 100f, 80f, 80f, 80f).half, 0f)
    }
}
