package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.syncloud.mood.cube.DefaultDimensions

class CircleNodesTest {

    private val nodes = CircleNodes.of(DefaultDimensions.ALL)

    @Test
    fun fourteenEndsInCarouselOrderHighThenLow() {
        assertEquals(14, nodes.size)
        assertEquals((0 until 14).toList(), nodes.map { it.index })
        assertEquals(
            listOf(
                "ENERGETIC", "HAPPY", "NEW", "ELECTRONIC", "INSTRUMENTAL", "NICHE", "MODERN",
                "CALM", "MELANCHOLIC", "KNOWN", "ACOUSTIC", "VOCAL", "MAINSTREAM", "RETRO",
            ),
            nodes.map { it.label },
        )
    }

    @Test
    fun oppositeNodeIsTheOtherEndOfTheSameDimension() {
        nodes.forEach { node ->
            val other = CircleNodes.opposite(nodes, node)
            assertEquals(node.key, other.key)
            assertNotEquals(node.high, other.high)
            assertEquals(node, CircleNodes.opposite(nodes, other))
        }
    }
}
