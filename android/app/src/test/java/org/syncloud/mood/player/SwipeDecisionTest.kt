package org.syncloud.mood.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeDecisionTest {

    private val width = 1000f

    @Test
    fun aLongLeftSwipeDislikes() {
        assertTrue(SwipeDecision.dislikes(-290f, 0f, width))
        assertFalse(SwipeDecision.dislikes(-270f, 0f, width))
    }

    @Test
    fun aShortFastFlingLeftDislikes() {
        assertTrue(SwipeDecision.dislikes(-90f, -1500f, width))
        assertFalse(SwipeDecision.dislikes(-60f, -1500f, width))
        assertFalse(SwipeDecision.dislikes(-90f, -600f, width))
    }

    @Test
    fun swipingRightNeverDislikes() {
        assertFalse(SwipeDecision.dislikes(80f, 3000f, width))
        assertFalse(SwipeDecision.dislikes(0f, -3000f, width))
        assertFalse(SwipeDecision.dislikes(-500f, 0f, 0f))
    }

    @Test
    fun theStripFollowsLeftFreelyAndResistsRight() {
        assertEquals(-120f, SwipeDecision.follow(-100f, -20f, width), 0.001f)
        assertEquals(10f, SwipeDecision.follow(0f, 40f, width), 0.001f)
        assertEquals(-600f, SwipeDecision.follow(-590f, -50f, width), 0.001f)
        assertEquals(80f, SwipeDecision.follow(78f, 40f, width), 0.001f)
    }
}
