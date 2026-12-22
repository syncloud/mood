package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.syncloud.mood.cube.DefaultDimensions

class CircleControllerTest {

    private val nodes = CircleNodes.of(DefaultDimensions.ALL)
    private fun node(label: String): CircleNode = nodes.first { it.label == label }
    private val second = 1_000_000_000L

    private fun controller(vararg labels: String): CircleController =
        CircleController(CirclePath(labels.map { node(it) }), slop = 10f)

    private fun CircleController.tap(label: String): CircleOutcome {
        down(node(label), CircleZone.RING, 100f, 100f)
        return up(CircleZone.RING)
    }

    private fun CircleController.tapCentre(): CircleOutcome {
        down(null, CircleZone.CENTRE, 500f, 500f)
        return up(CircleZone.CENTRE)
    }

    private fun labels(path: CirclePath): List<String> = path.nodes.map { it.label }

    @Test
    fun tapsToggleNodesInSelectionOrder() {
        val c = controller()

        assertEquals(CircleAction.SELECTED, c.tap("NEW").action)
        c.tap("HAPPY")
        assertEquals(listOf("NEW", "HAPPY"), labels(c.selection))
        c.tap("NEW")
        assertEquals(listOf("HAPPY"), labels(c.selection))
    }

    @Test
    fun tappingTheOppositeEndReplacesItInPlace() {
        val c = controller("NEW", "HAPPY", "ELECTRONIC")

        c.tap("MELANCHOLIC")

        assertEquals(listOf("NEW", "MELANCHOLIC", "ELECTRONIC"), labels(c.selection))
    }

    @Test
    fun aCentreTapPlaysOnlyWithASelection() {
        assertEquals(CircleAction.NONE, controller().tapCentre().action)

        val outcome = controller("NEW", "CALM").tapCentre()

        assertEquals(CircleAction.PLAY, outcome.action)
        assertEquals(listOf("NEW", "CALM"), labels(outcome.path))
    }

    @Test
    fun tapsOnNodesNeverPlay() {
        val c = controller()
        listOf("NEW", "CALM", "VOCAL", "CALM", "ENERGETIC").forEach {
            val action = c.tap(it).action
            assertEquals(CircleAction.SELECTED, action)
        }
    }

    @Test
    fun aTapOutsideTheRingClearsTheSelection() {
        val c = controller("NEW", "CALM")
        c.down(null, CircleZone.OUTSIDE, 5f, 5f)

        val outcome = c.up(CircleZone.OUTSIDE)

        assertEquals(CircleAction.CLEARED, outcome.action)
        assertEquals(listOf("NEW", "CALM"), labels(outcome.path))
        assertEquals(emptyList<String>(), labels(c.selection))
        c.down(null, CircleZone.OUTSIDE, 5f, 5f)
        assertEquals(CircleAction.NONE, c.up(CircleZone.OUTSIDE).action)
    }

    @Test
    fun aStrokeFromASelectedNodeContinuesTheSelection() {
        val c = controller("NEW", "CALM")
        c.down(node("CALM"), CircleZone.RING, 100f, 100f)

        c.move(160f, 100f, listOf(node("ELECTRONIC")), CircleZone.RING, 0L)

        assertEquals(listOf("NEW", "CALM", "ELECTRONIC"), labels(c.shown))
    }

    @Test
    fun aStrokeFromAnUnselectedNodeStartsFreshAndACancelRestoresTheSelection() {
        val c = controller("NEW", "CALM")
        c.down(node("VOCAL"), CircleZone.RING, 100f, 100f)

        val added = c.move(160f, 100f, listOf(node("HAPPY")), CircleZone.RING, 0L)
        assertEquals(listOf("VOCAL", "HAPPY"), added.map { it.label })
        assertEquals(listOf("VOCAL", "HAPPY"), labels(c.shown))

        val outcome = c.up(CircleZone.RING)
        assertEquals(CircleAction.CANCELLED, outcome.action)
        assertEquals(listOf("VOCAL", "HAPPY"), labels(outcome.path))
        assertEquals(listOf("NEW", "CALM"), labels(c.selection))
    }

    @Test
    fun aCompletedHoldPlaysAndBecomesTheSelection() {
        val c = controller("NEW")
        c.down(node("NEW"), CircleZone.RING, 100f, 100f)
        c.move(160f, 100f, listOf(node("HAPPY")), CircleZone.RING, 0L)
        c.move(500f, 500f, emptyList(), CircleZone.CENTRE, 1 * second)

        assertNull(c.tick(2 * second))
        val played = c.tick(3 * second)

        assertEquals(listOf("NEW", "HAPPY"), played?.let { labels(it) })
        assertEquals(CircleAction.NONE, c.up(CircleZone.CENTRE).action)
        assertEquals(listOf("NEW", "HAPPY"), labels(c.selection))
    }

    @Test
    fun aDragFromEmptySpaceStartsAStrokeAtTheFirstNodeItReaches() {
        val c = controller()
        c.down(null, CircleZone.RING, 100f, 100f)

        c.move(160f, 100f, listOf(node("NICHE"), node("MODERN")), CircleZone.RING, 0L)

        assertEquals(listOf("NICHE", "MODERN"), labels(c.shown))
    }

    @Test
    fun movingWithinTheSlopIsStillATap() {
        val c = controller()
        c.down(node("NEW"), CircleZone.RING, 100f, 100f)
        c.move(105f, 104f, listOf(node("HAPPY")), CircleZone.RING, 0L)

        assertEquals(CircleAction.SELECTED, c.up(CircleZone.RING).action)
        assertEquals(listOf("NEW"), labels(c.selection))
    }

    @Test
    fun mixingTapsAndAStrokeThenACentreTap() {
        val c = controller()
        c.tap("NEW")
        c.tap("CALM")
        c.down(node("CALM"), CircleZone.RING, 100f, 100f)
        c.move(160f, 100f, listOf(node("VOCAL")), CircleZone.RING, 0L)
        c.move(500f, 500f, emptyList(), CircleZone.CENTRE, 0L)
        c.tick(3 * second)
        c.up(CircleZone.CENTRE)
        c.tap("VOCAL")

        val outcome = c.tapCentre()

        assertEquals(CircleAction.PLAY, outcome.action)
        assertEquals(listOf("NEW", "CALM"), labels(outcome.path))
    }
}
