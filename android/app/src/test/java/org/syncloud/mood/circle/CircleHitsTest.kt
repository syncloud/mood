package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CircleHitsTest {

    private val nodes = listOf(
        CircleNode(0, "energy", true, "ENERGETIC"),
        CircleNode(1, "mood", true, "HAPPY"),
        CircleNode(2, "energy", false, "CALM"),
        CircleNode(3, "mood", false, "MELANCHOLIC"),
    )
    private val layout = CircleLayout(
        centreX = 500f,
        centreY = 500f,
        radiusX = 400f,
        radiusY = 400f,
        rotation = 0f,
        tilt = 0f,
        nodes = nodes,
        points = listOf(CirclePoint(500f, 100f), CirclePoint(900f, 500f), CirclePoint(500f, 900f), CirclePoint(100f, 500f)),
        pills = List(4) { CirclePill("", 0f, 0f, 0f, 0f, 0f, 0f) },
    )
    private val hits = CircleHits(radius = 70f)

    @Test
    fun aTouchNearANodeHitsIt() {
        assertEquals(nodes[1], hits.at(layout, 860f, 530f))
        assertNull(hits.at(layout, 500f, 500f))
        assertEquals(nodes[1], hits.at(layout, 800f, 500f, reach = 105f))
    }

    @Test
    fun aFastStrokeCollectsEveryNodeItCrossesInOrder() {
        val crossed = hits.crossed(layout, CirclePoint(500f, 60f), CirclePoint(500f, 950f))

        assertEquals(listOf(nodes[0], nodes[2]), crossed)
    }

    @Test
    fun theOrderFollowsTheStrokeDirection() {
        val crossed = hits.crossed(layout, CirclePoint(950f, 520f), CirclePoint(60f, 480f))

        assertEquals(listOf(nodes[1], nodes[3]), crossed)
    }

    @Test
    fun nodesNearTheSegmentButNotOnItAreMissed() {
        assertEquals(emptyList<CircleNode>(), hits.crossed(layout, CirclePoint(300f, 300f), CirclePoint(700f, 300f)))
    }

    @Test
    fun aStillFingerActsLikeATouch() {
        assertEquals(listOf(nodes[2]), hits.crossed(layout, CirclePoint(520f, 880f), CirclePoint(520f, 880f)))
    }
}
