package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class FisheyeTest {

    private val fisheye = Fisheye()
    private val count = 14
    private val base = (0 until count).map { (2.0 * PI * it / count).toFloat() }

    @Test
    fun theWarpIsMonotonicAndKeepsTheOrderForEveryFingerAngle() {
        (0 until 360).forEach { degrees ->
            val finger = Math.toRadians(degrees.toDouble()).toFloat()
            listOf(0.1f, fisheye.maxStrength / 2f, fisheye.maxStrength).forEach { strength ->
                val ordered = base.sortedBy { Fisheye.wrap(it - finger) }
                val warped = ordered.map { finger + Fisheye.wrap(fisheye.warp(it, finger, strength) - finger) }
                warped.zipWithNext().forEach { (a, b) -> assertTrue("finger $degrees", b > a) }
                assertTrue(warped.last() - warped.first() < 2f * PI.toFloat())
            }
        }
    }

    @Test
    fun theNodeUnderTheFingerStaysAndOppositeEndsStayRoughlyOpposite() {
        val finger = 1.1f
        assertEquals(finger, fisheye.warp(finger, finger, fisheye.maxStrength), 0.0001f)
        assertEquals(Fisheye.wrap(finger + PI.toFloat()), Fisheye.wrap(fisheye.warp(finger + PI.toFloat(), finger, fisheye.maxStrength)), 0.0001f)
        base.forEach { angle ->
            val a = fisheye.warp(angle, finger, fisheye.maxStrength)
            val b = fisheye.warp(angle + PI.toFloat(), finger, fisheye.maxStrength)
            val apart = kotlin.math.abs(Fisheye.wrap(b - a))
            assertTrue(apart > 0.8f * PI.toFloat())
        }
    }

    @Test
    fun spacingGrowsNearTheFingerAndShrinksFarAway() {
        val finger = 0.4f
        assertTrue(fisheye.gain(finger, finger, fisheye.maxStrength) > 1.3f)
        assertTrue(fisheye.gain(finger + PI.toFloat(), finger, fisheye.maxStrength) < 0.95f)
        assertTrue(fisheye.gain(finger + PI.toFloat(), finger, fisheye.maxStrength) > 0f)
        val near = fisheye.warp(finger + 0.2f, finger, fisheye.maxStrength) - fisheye.warp(finger - 0.2f, finger, fisheye.maxStrength)
        val far = Fisheye.wrap(fisheye.warp(finger + PI.toFloat() + 0.2f, finger, fisheye.maxStrength) - fisheye.warp(finger + PI.toFloat() - 0.2f, finger, fisheye.maxStrength))
        assertTrue(near > 0.4f * 1.25f)
        assertTrue(far < 0.4f)
    }

    @Test
    fun strengthRisesTowardsTheRingAndEasesOffInTheCentre() {
        val centre = CircleLayout.CENTRE_FRACTION
        assertEquals(0f, fisheye.strength(0.1f, centre), 0f)
        assertEquals(0f, fisheye.strength(centre, centre), 0f)
        assertTrue(fisheye.strength(0.6f, centre) > 0f)
        assertEquals(fisheye.maxStrength, fisheye.strength(1f, centre), 0.0001f)
        assertTrue(fisheye.strength(1.6f, centre) < fisheye.maxStrength)
        assertEquals(0f, fisheye.strength(2.5f, centre), 0f)
    }
}
