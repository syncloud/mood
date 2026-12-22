package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class FaceTapTest {

    private val layout = CubeLayout(centreX = 610f, centreY = 1400f, half = 566f)
    private val tap = FaceTap(layout)

    @Test
    fun centreAndFlatPartMapLinearlyWithBottomLeftAsOrigin() {
        assertClose(PlatePoint(0.5f, 0.5f), tap.pointAt(610f, 1400f))
        assertClose(PlatePoint(0.75f, 0.25f), tap.pointAt(610f + 283f, 1400f + 283f))
        assertClose(PlatePoint(0.1f, 0.9f), tap.pointAt(610f - 0.8f * 566f, 1400f - 0.8f * 566f))
    }

    @Test
    fun theMarkIsDrawnExactlyWhereTheFingerTapped() {
        val taps = listOf(
            610f to 1400f,
            200f to 1100f,
            70f to 1400f,
            610f to 860f,
            1110f to 1890f,
            110f to 910f,
        )
        taps.forEach { (x, y) ->
            val point = tap.pointAt(x, y)
            assertNotNull("tap $x,$y should land on the cube", point)
            val shown = tap.screenOf(point!!)
            assertTrue("mark at ${shown.x},${shown.y} for tap $x,$y", hypot(shown.x - x, shown.y - y) < 1f)
        }
    }

    @Test
    fun bevelTapsStillLandUnderTheFinger() {
        val nearEdge = tap.pointAt(layout.left + 30f, 1400f)

        assertNotNull(nearEdge)
        assertTrue(nearEdge!!.u < 0.06f)
        val shown = tap.screenOf(nearEdge)
        assertEquals(layout.left + 30f, shown.x, 1f)
    }

    @Test
    fun tapsOffTheRoundedCubeMiss() {
        assertNull(tap.pointAt(layout.left + 2f, layout.top + 2f))
        assertNull(tap.pointAt(5f, 5f))
        assertNull(FaceTap(CubeLayout(0f, 0f, 0f)).pointAt(0f, 0f))
    }

    @Test
    fun valuesStayWithinTheFace() {
        listOf(layout.left + 20f to layout.top + 20f, layout.right - 20f to layout.bottom - 20f).forEach { (x, y) ->
            tap.pointAt(x, y)?.let { point ->
                assertTrue(point.u in 0f..1f && point.v in 0f..1f)
            }
        }
    }

    private fun assertClose(expected: PlatePoint, actual: PlatePoint?) {
        assertNotNull(actual)
        assertEquals(expected.u, actual!!.u, 0.0005f)
        assertEquals(expected.v, actual.v, 0.0005f)
    }
}
