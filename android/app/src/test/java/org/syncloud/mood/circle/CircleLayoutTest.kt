package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.cube.DefaultDimensions
import org.syncloud.mood.cube.TextExtent
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class CircleLayoutTest {

    private val nodes = CircleNodes.of(DefaultDimensions.ALL)
    private val textPx = 24.75f
    private val measure: (String) -> TextExtent = { text -> TextExtent(text.length * 20.5f, 29f, 23f) }
    private val left = 44f
    private val top = 250f
    private val right = 1176f
    private val bottom = 2380f
    private val clearance = 30f
    private val spacing = 6f
    private val style = CirclePillStyle.of(textPx, gap = 33f)
    private val fisheye = Fisheye()
    private val layout = CircleLayout.fit(nodes, left, top, right, bottom, style, clearance, spacing, measure, fisheye)

    @Test
    fun atRestNoPillsOverlapOrCoverADotAndAllAreOnScreen() {
        assertEquals(emptyList<Pair<CirclePill, CirclePill>>(), layout.overlapping(spacing))
        assertEquals(emptyList<Pair<CirclePill, CircleNode>>(), layout.covered(clearance))
        assertTrue(layout.onScreen(left, top, right, bottom))
    }

    @Test
    fun atFullSpreadNothingOverlapsForAnyFingerAngle() {
        (0 until 360).forEach { degrees ->
            val warped = layout.warped(fisheye, Math.toRadians(degrees.toDouble()).toFloat(), fisheye.maxStrength)
            assertEquals("finger $degrees", emptyList<Pair<CirclePill, CirclePill>>(), warped.overlapping(spacing))
            assertEquals("finger $degrees", emptyList<Pair<CirclePill, CircleNode>>(), warped.covered(clearance))
            assertTrue("finger $degrees", warped.onScreen(left, top, right, bottom))
        }
    }

    @Test
    fun pillsMoveAndShrinkWithTheirNodes() {
        val finger = layout.restAngle(nodes[3])
        val warped = layout.warped(fisheye, finger, fisheye.maxStrength)
        val far = nodes[10]

        assertTrue(warped.point(nodes[4]) != layout.point(nodes[4]))
        assertTrue(warped.pill(far).scale < 1f)
        assertEquals(1f, warped.pill(nodes[3]).scale, 0f)
        assertEquals(layout, layout.warped(fisheye, finger, 0f))
    }

    @Test
    fun allPillsShareTheSameRisingTilt() {
        assertEquals((PI / 6).toFloat(), layout.tilt, 0.0001f)
        val corners = layout.pills.first().corners(layout.tilt)
        assertEquals((PI / 6).toFloat(), atan2(-(corners[1].y - corners[0].y), corners[1].x - corners[0].x), 0.0001f)
    }

    @Test
    fun oppositeEndsAreDiametricallyOppositeAtRest() {
        nodes.forEach { node ->
            val p = layout.point(node)
            val q = layout.point(CircleNodes.opposite(nodes, node))
            assertEquals(layout.centreX * 2f, p.x + q.x, 0.01f)
            assertEquals(layout.centreY * 2f, p.y + q.y, 0.01f)
        }
    }

    @Test
    fun nodesStepEvenlyAroundTheRingAtRest() {
        nodes.forEach { node ->
            val a = CircleLayout.angle(node.index, nodes.size, layout.rotation)
            assertEquals(layout.centreX + layout.radiusX * cos(a), layout.point(node).x, 0.01f)
            assertEquals(layout.centreY + layout.radiusY * sin(a), layout.point(node).y, 0.01f)
        }
        assertTrue(layout.radiusY >= layout.radiusX)
    }

    @Test
    fun theRingUsesTheSpaceTheLabelsLeave() {
        assertTrue("radius ${layout.radiusX}", layout.radiusX > 280f)
    }

    @Test
    fun hitTestingFollowsTheWarpedNodesWithLargerTargetsNearTheFinger() {
        val target = nodes[5]
        val warped = layout.warped(fisheye, layout.restAngle(target), fisheye.maxStrength)
        val hits = CircleHits(radius = 40f)
        val p = warped.point(target)

        assertEquals(target, hits.at(warped, p.x, p.y))
        assertTrue(warped.hitScale[target.index] > 1f)
        assertEquals(1f, warped.hitScale[nodes[12].index], 0f)
        assertEquals(target, hits.at(warped, p.x + 40f * 1.05f, p.y))
    }

    @Test
    fun aTapOnAPillFindsItsNode() {
        val pill = layout.pill(nodes[2])

        assertEquals(nodes[2], CircleHits(28f).pillAt(layout, pill.centreX, pill.centreY))
    }

    @Test
    fun theCentreZoneIsAQuarterOfTheRing() {
        assertEquals(0.28f * minOf(layout.radiusX, layout.radiusY), layout.centreRadius, 0.001f)
        assertTrue(layout.inCentre(layout.centreX + layout.centreRadius * 0.9f, layout.centreY))
        assertTrue(!layout.inCentre(layout.centreX + layout.centreRadius * 1.1f, layout.centreY))
        assertEquals(1f, layout.rho(layout.centreX + layout.radiusX, layout.centreY), 0.0001f)
    }

    @Test
    fun hugeTextStillGivesAUsableRing() {
        val huge: (String) -> TextExtent = { text -> TextExtent(text.length * 40f, 56f, 44f) }
        val crowded = CircleLayout.fit(nodes, left, top, right, bottom, CirclePillStyle.of(48f, 33f), clearance, spacing, huge, fisheye)

        assertNotNull(crowded)
        assertTrue(crowded.radiusX > 0f)
    }
}
