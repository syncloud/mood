package org.syncloud.mood.circle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.cube.Axis
import org.syncloud.mood.cube.DefaultDimensions

class CirclePathTest {

    private val nodes = CircleNodes.of(DefaultDimensions.ALL)
    private fun node(label: String): CircleNode = nodes.first { it.label == label }

    @Test
    fun nodesAreAddedInOrder() {
        val path = CirclePath().add(node("NEW")).add(node("MELANCHOLIC")).add(node("ELECTRONIC"))

        assertEquals(listOf("NEW", "MELANCHOLIC", "ELECTRONIC"), path.nodes.map { it.label })
        assertEquals("NEW · MELANCHOLIC · ELECTRONIC", path.status)
    }

    @Test
    fun passingANodeAgainDoesNothing() {
        val path = CirclePath().add(node("NEW")).add(node("HAPPY")).add(node("NEW"))

        assertEquals(listOf("NEW", "HAPPY"), path.nodes.map { it.label })
    }

    @Test
    fun theOppositeEndIsBlockedOnceOneEndIsChosen() {
        val path = CirclePath().add(node("NEW"))

        assertTrue(path.blocked(node("KNOWN")))
        assertFalse(path.blocked(node("NEW")))
        assertFalse(path.blocked(node("CALM")))
        assertEquals(path, path.add(node("KNOWN")))
    }

    @Test
    fun axesAreBinaryInPathOrder() {
        val path = CirclePath().add(node("NEW")).add(node("MELANCHOLIC")).add(node("ELECTRONIC"))

        assertEquals(
            listOf(Axis("novelty", 1.0), Axis("mood", 0.0), Axis("electronic", 1.0)),
            path.axes(),
        )
    }

    @Test
    fun allSevenDimensionsAtMost() {
        var path = CirclePath()
        nodes.forEach { path = path.add(it) }

        assertEquals(7, path.nodes.size)
        assertEquals(7, path.axes().map { it.key }.toSet().size)
    }

    @Test
    fun toggleAddsRemovesAndReplacesTheOppositeEnd() {
        val path = CirclePath().toggle(node("NEW")).toggle(node("HAPPY"))

        assertEquals(listOf("NEW", "HAPPY"), path.nodes.map { it.label })
        assertEquals(listOf("HAPPY"), path.toggle(node("NEW")).nodes.map { it.label })
        assertEquals(listOf("KNOWN", "HAPPY"), path.toggle(node("KNOWN")).nodes.map { it.label })
    }

    @Test
    fun anEmptyPathSendsNothing() {
        assertTrue(CirclePath().isEmpty)
        assertEquals(emptyList<Axis>(), CirclePath().axes())
        assertEquals("", CirclePath().status)
    }
}
