package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.cube.DefaultDimensions

class CircleHoldTest {

    private val nodes = CircleNodes.of(DefaultDimensions.ALL)
    private fun node(label: String): CircleNode = nodes.first { it.label == label }
    private val second = 1_000_000_000L

    private fun started(): CircleHold = CircleHold().also { it.begin(node("NEW")) }

    @Test
    fun holdingInTheCentreForTwoSecondsFires() {
        val hold = started()
        hold.move(listOf(node("MELANCHOLIC")), inCentre = false, now = 0L)

        hold.move(emptyList(), inCentre = true, now = 1 * second)
        assertFalse(hold.ready(2 * second))
        assertEquals(0.5f, hold.progress(2 * second), 0.001f)
        assertTrue(hold.ready(3 * second))

        val path = hold.fire()
        assertEquals(listOf("NEW", "MELANCHOLIC"), path.nodes.map { it.label })
        assertTrue(hold.lift())
    }

    @Test
    fun leavingTheCentreResetsTheCountdown() {
        val hold = started()
        hold.move(emptyList(), inCentre = true, now = 0L)
        hold.move(emptyList(), inCentre = false, now = (1.5 * second).toLong())

        assertEquals(0f, hold.progress(2 * second), 0f)
        hold.move(emptyList(), inCentre = true, now = 2 * second)
        assertFalse(hold.ready(3 * second))
        assertTrue(hold.ready(4 * second))
    }

    @Test
    fun liftingBeforeTheCountdownEndsCancels() {
        val hold = started()
        hold.move(emptyList(), inCentre = true, now = 0L)

        assertFalse(hold.lift())
        assertFalse(hold.fired)
    }

    @Test
    fun liftingOutsideTheCentreCancels() {
        val hold = started()
        hold.move(listOf(node("HAPPY")), inCentre = false, now = 0L)

        assertFalse(hold.lift())
    }

    @Test
    fun aTapOnANodeAloneNeverPlays() {
        val hold = started()

        assertFalse(hold.ready(10 * second))
        assertFalse(hold.lift())
    }

    @Test
    fun nodesAreNotAddedWhileInTheCentre() {
        val hold = started()

        val added = hold.move(listOf(node("HAPPY")), inCentre = true, now = 0L)

        assertEquals(emptyList<CircleNode>(), added)
        assertEquals(listOf("NEW"), hold.path.nodes.map { it.label })
    }

    @Test
    fun nodesCrossedOutsideAreAddedOnceAndOppositesIgnored() {
        val hold = started()

        val added = hold.move(listOf(node("HAPPY"), node("KNOWN"), node("NEW"), node("CALM")), inCentre = false, now = 0L)

        assertEquals(listOf("HAPPY", "CALM"), added.map { it.label })
        assertEquals(listOf("NEW", "HAPPY", "CALM"), hold.path.nodes.map { it.label })
    }

    @Test
    fun nothingChangesAfterFiring() {
        val hold = started()
        hold.move(emptyList(), inCentre = true, now = 0L)
        hold.fire()

        assertEquals(emptyList<CircleNode>(), hold.move(listOf(node("HAPPY")), inCentre = false, now = 3 * second))
        assertFalse(hold.ready(5 * second))
        assertEquals(1f, hold.progress(5 * second), 0f)
    }
}
