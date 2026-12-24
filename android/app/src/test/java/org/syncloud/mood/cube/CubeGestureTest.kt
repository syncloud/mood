package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class CubeGestureTest {

    private val quarter = CubeGesture.QUARTER_TURN

    private fun gesture(): CubeGesture = CubeGesture(dragSpanPx = 600f, lockSlopPx = 12f).also { it.start() }

    @Test
    fun noAxisUntilTheFingerMovesPastTheSlop() {
        val gesture = gesture()

        gesture.drag(10f, 3f)

        assertEquals(DragAxis.NONE, gesture.axis)
        assertEquals(0f, gesture.angle, 0f)
    }

    @Test
    fun locksHorizontalWhenSidewaysDominates() {
        val gesture = gesture()

        gesture.drag(10f, 3f)
        gesture.drag(8f, 2f)

        assertEquals(DragAxis.HORIZONTAL, gesture.axis)
        assertEquals(18f / 600f * quarter, gesture.angle, 0.0001f)
    }

    @Test
    fun locksVerticalWhenUpDownDominates() {
        val gesture = gesture()

        gesture.drag(3f, 20f)

        assertEquals(DragAxis.VERTICAL, gesture.axis)
    }

    @Test
    fun lockedAxisIgnoresTheOtherDirection() {
        val gesture = gesture()
        gesture.drag(20f, 0f)
        val before = gesture.angle

        gesture.drag(0f, 300f)

        assertEquals(DragAxis.HORIZONTAL, gesture.axis)
        assertEquals(before, gesture.angle, 0f)
    }

    @Test
    fun angleFollowsTheFinger() {
        val gesture = gesture()

        gesture.drag(15f, 0f)
        gesture.drag(285f, 0f)

        assertEquals(quarter / 2f, gesture.angle, 0.0001f)
    }

    @Test
    fun angleIsClampedToAQuarterTurn() {
        val gesture = gesture()
        gesture.drag(2_000f, 0f)
        assertEquals(quarter, gesture.angle, 0.0001f)
        assertEquals(1, gesture.release(0f, 0f))

        val back = gesture()
        back.drag(0f, -2_000f)
        assertEquals(-quarter, back.angle, 0.0001f)
        assertEquals(-1, back.release(0f, 0f))
    }

    @Test
    fun snapsToTheNextFacePastThirtyDegrees() {
        val gesture = gesture()

        gesture.drag(250f, 0f)

        assertEquals(1, gesture.release(0f, 0f))
    }

    @Test
    fun returnsUnderThirtyDegrees() {
        val gesture = gesture()

        gesture.drag(150f, 0f)

        assertEquals(0, gesture.release(0f, 0f))
    }

    @Test
    fun snapsBackwardsForANegativeDrag() {
        val gesture = gesture()

        gesture.drag(-250f, 0f)

        assertEquals(-1, gesture.release(0f, 0f))
    }

    @Test
    fun fastFlingTurnsEvenWithASmallAngle() {
        val gesture = gesture()

        gesture.drag(60f, 0f)

        assertEquals(1, gesture.release(1_500f, 0f))
    }

    @Test
    fun flingBackCancelsTheTurn() {
        val gesture = gesture()

        gesture.drag(250f, 0f)

        assertEquals(0, gesture.release(-1_500f, 0f))
    }

    @Test
    fun verticalGestureOnlyUsesVerticalVelocity() {
        val gesture = gesture()

        gesture.drag(0f, 60f)

        assertEquals(0, gesture.release(5_000f, 0f))
        assertEquals(1, gesture.release(0f, 1_500f))
    }

    @Test
    fun releaseWithoutALockDoesNothing() {
        val gesture = gesture()

        gesture.drag(4f, 4f)

        assertEquals(0, gesture.release(5_000f, 5_000f))
    }

    @Test
    fun startResetsThePreviousGesture() {
        val gesture = gesture()
        gesture.drag(300f, 0f)

        gesture.start()

        assertEquals(DragAxis.NONE, gesture.axis)
        assertEquals(0f, gesture.angle, 0f)
    }
}
