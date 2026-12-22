package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.cube.Dimension

class CarouselTest {

    private val carousel = Carousel(DefaultDimensions.ALL)
    private val keys = DefaultDimensions.ALL.map { it.key }
    private val start = FaceAxes("energy", "mood")

    @Test
    fun startsOnEnergyAndMood() {
        assertEquals(start, carousel.defaultFace())
    }

    @Test
    fun swipeLeftShowsTheNextHorizontalAxisSkippingTheVerticalOne() {
        assertEquals(FaceAxes("novelty", "mood"), carousel.turn(start, DragAxis.HORIZONTAL, -1))
    }

    @Test
    fun swipeRightShowsThePreviousHorizontalAxis() {
        assertEquals(FaceAxes("era", "mood"), carousel.turn(start, DragAxis.HORIZONTAL, 1))
    }

    @Test
    fun swipeUpShowsTheNextVerticalAxis() {
        assertEquals(FaceAxes("energy", "novelty"), carousel.turn(start, DragAxis.VERTICAL, -1))
    }

    @Test
    fun swipeDownShowsThePreviousVerticalAxisSkippingTheHorizontalOne() {
        assertEquals(FaceAxes("energy", "era"), carousel.turn(start, DragAxis.VERTICAL, 1))
    }

    @Test
    fun horizontalTurnsChangeTheHorizontalAxisAndVerticalTurnsTheVerticalOne() {
        allFaces().forEach { face ->
            listOf(1, -1).forEach { step ->
                val sideways = carousel.turn(face, DragAxis.HORIZONTAL, step)
                assertEquals(face.yKey, sideways.yKey)
                assertNotEquals(face.xKey, sideways.xKey)
                val upDown = carousel.turn(face, DragAxis.VERTICAL, step)
                assertEquals(face.xKey, upDown.xKey)
                assertNotEquals(face.yKey, upDown.yKey)
            }
        }
    }

    @Test
    fun axesNeverCoincide() {
        allFaces().forEach { face ->
            listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
                listOf(1, -1).forEach { step ->
                    val next = carousel.turn(face, axis, step)
                    assertNotEquals(next.xKey, next.yKey)
                }
            }
        }
    }

    @Test
    fun nextAndPreviousAreInverse() {
        keys.forEach { skip ->
            keys.filter { it != skip }.forEach { key ->
                assertEquals(key, carousel.previous(carousel.next(key, skip), skip))
                assertEquals(key, carousel.next(carousel.previous(key, skip), skip))
            }
        }
        allFaces().forEach { face ->
            assertEquals(face, carousel.turn(carousel.turn(face, DragAxis.HORIZONTAL, 1), DragAxis.HORIZONTAL, -1))
            assertEquals(face, carousel.turn(carousel.turn(face, DragAxis.VERTICAL, -1), DragAxis.VERTICAL, 1))
        }
    }

    @Test
    fun cyclingVisitsEveryOtherDimensionAndWraps() {
        var face = start
        val seen = mutableListOf<String>()
        repeat(6) {
            face = carousel.turn(face, DragAxis.HORIZONTAL, -1)
            seen += face.xKey
        }
        assertEquals(listOf("novelty", "electronic", "instrumental", "obscurity", "era", "energy"), seen)
        assertTrue("mood" !in seen)
    }

    @Test
    fun fallsBackToTheBuiltInListWhenTheServerSendsTooFew() {
        assertEquals(DefaultDimensions.ALL, Carousel(emptyList()).dimensions)
        assertEquals(DefaultDimensions.ALL, Carousel(listOf(Dimension("energy", "Calm", "Energetic"))).dimensions)
    }

    @Test
    fun usesTheServerOrderAndLabels() {
        val server = Carousel(listOf(Dimension("mood", "Sad", "Glad"), Dimension("era", "Old", "New"), Dimension("energy", "Slow", "Fast")))

        assertEquals(FaceAxes("energy", "mood"), server.defaultFace())
        assertEquals(Dimension("era", "Old", "New"), server.dimension("era"))
        assertEquals(FaceAxes("era", "mood"), server.turn(FaceAxes("energy", "mood"), DragAxis.HORIZONTAL, -1))
    }

    @Test
    fun knowsWhetherAFaceFits() {
        assertTrue(carousel.contains(start))
        assertTrue(!carousel.contains(FaceAxes("energy", "energy")))
        assertTrue(!carousel.contains(FaceAxes("energy", "tempo")))
    }

    private fun allFaces(): List<FaceAxes> = keys.flatMap { x -> keys.filter { it != x }.map { y -> FaceAxes(x, y) } }
}
