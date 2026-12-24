package org.syncloud.mood.engine.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectTest {

    @Test
    fun distanceUsesOnlyRequestedAxes() {
        val song = Point(values = mapOf(AxisKeys.ENERGY to 0.7, AxisKeys.MOOD to 0.5, AxisKeys.NOVELTY to 0.7))
        val byEnergy = Selection.distance(song, listOf(Axis(AxisKeys.ENERGY, 0.5)))!!
        val byNovelty = Selection.distance(song, listOf(Axis(AxisKeys.NOVELTY, 0.5)))!!
        assertTrue("novelty gap should cost more: $byNovelty <= $byEnergy", byNovelty > byEnergy)
        assertEquals(0.0, Selection.distance(song, listOf(Axis(AxisKeys.MOOD, 0.5)))!!, 0.0)
        assertNull("a song without an era value must be skipped on the era axis", Selection.distance(song, listOf(Axis(AxisKeys.ENERGY, 0.5), Axis(AxisKeys.ERA, 0.5))))
    }

    @Test
    fun selectRanksExcludesAndLimitsArtists() {
        fun point(uri: String, artist: String, track: String, electronic: Double, instrumental: Double) =
            Point(uri = uri, artistKey = artist, trackKey = track, values = mapOf(AxisKeys.ELECTRONIC to electronic, AxisKeys.INSTRUMENTAL to instrumental))
        val points = listOf(
            point("a1", "a", "a|1", 0.9, 0.9),
            point("a2", "a", "a|2", 0.88, 0.9),
            point("a3", "a", "a|3", 0.87, 0.9),
            point("b1", "b", "b|1", 0.8, 0.85),
            point("b1dup", "b", "b|1", 0.8, 0.85),
            point("c1", "c", "c|1", 0.9, 0.9),
            Point(uri = "nodata", artistKey = "e", trackKey = "e|1", values = mapOf(AxisKeys.NOVELTY to 1.0)),
            point("far", "d", "d|1", 0.1, 0.1),
        )
        val axes = listOf(Axis(AxisKeys.ELECTRONIC, 0.9), Axis(AxisKeys.INSTRUMENTAL, 0.9))

        val picks = Selection.select(points, axes, setOf("c1"), 10, 2)

        assertEquals(listOf("a1", "a2", "b1", "far"), picks.map { it.point.uri })
        assertEquals("exact match distance", 0.0, picks[0].distance, 0.0)
    }

    @Test
    fun selectPrefersTasteWhenEquallyClose() {
        val points = listOf(
            Point(uri = "plain", artistKey = "p", trackKey = "p|1", values = mapOf(AxisKeys.ENERGY to 0.6, AxisKeys.MOOD to 0.4), audio = 0.2),
            Point(uri = "liked", artistKey = "l", trackKey = "l|1", values = mapOf(AxisKeys.ENERGY to 0.4, AxisKeys.MOOD to 0.6), audio = 0.9),
        )

        val picks = Selection.select(points, listOf(Axis(AxisKeys.ENERGY, 0.5), Axis(AxisKeys.MOOD, 0.5)), emptySet(), 1, 2)

        assertEquals(listOf("liked"), picks.map { it.point.uri })
    }
}
