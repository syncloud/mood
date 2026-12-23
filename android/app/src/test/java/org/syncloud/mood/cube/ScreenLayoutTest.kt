package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLayoutTest {

    private val layout = ScreenLayout.compute(
        width = 1220f,
        height = 2712f,
        safeTop = 110f,
        safeBottom = 66f,
        mapHeight = 520f,
        statusHeight = 55f,
        stripHeight = 176f,
        margin = 44f,
    )

    @Test
    fun mapSitsUnderTheStatusBarAndTheStatusLineUnderTheMap() {
        assertEquals(132f, layout.mapTop, 0.001f)
        assertEquals(132f + 520f + 22f, layout.statusTop, 0.001f)
    }

    @Test
    fun cubeFillsTheSpaceBetweenStatusLineAndStrip() {
        val cube = layout.cube
        val top = layout.statusTop + 55f + 22f
        val bottom = 2712f - 66f - 176f - 44f

        assertTrue(cube.top >= top - 0.001f)
        assertTrue(cube.bottom <= bottom + 0.001f)
        assertEquals(610f, cube.centreX, 0.001f)
        assertEquals((top + bottom) / 2f, cube.centreY, 0.001f)
        assertEquals((1220f - 2 * 44f) / 2f, cube.half, 0.001f)
    }

    @Test
    fun pickerAreaRunsFromUnderTheStatusLineToAboveTheStrip() {
        assertEquals(layout.statusTop + 55f + 22f, layout.areaTop, 0.001f)
        assertEquals(2712f - 66f - 176f - 44f, layout.areaBottom, 0.001f)
    }

    @Test
    fun withoutTheMapTheStatusLineMovesUp() {
        val circle = ScreenLayout.compute(1220f, 2712f, 110f, 66f, 0f, 55f, 176f, 44f)

        assertEquals(132f, circle.statusTop, 0.001f)
        assertEquals(132f + 55f + 22f, circle.areaTop, 0.001f)
    }

    @Test
    fun shortScreensShrinkTheCubeToFit() {
        val short = ScreenLayout.compute(1220f, 1500f, 110f, 66f, 520f, 55f, 176f, 44f)

        assertTrue(short.cube.half < (1220f - 88f) / 2f)
        assertTrue(short.cube.top >= short.statusTop + 55f)
        assertTrue(short.cube.bottom <= 1500f - 66f - 176f - 44f + 0.001f)
    }
}
