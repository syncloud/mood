package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceHuesTest {

    private val carousel = Carousel(DefaultDimensions.ALL)
    private val face = FaceAxes("energy", "mood")

    @Test
    fun aPairAlwaysGetsTheSameHue() {
        assertEquals(PairHue.of(FaceAxes("energy", "mood")), PairHue.of(FaceAxes("energy", "mood")), 0f)
    }

    @Test
    fun huesStayInRangeAndDiffer() {
        val keys = DefaultDimensions.ALL.map { it.key }
        val hues = keys.flatMap { x -> keys.filter { it != x }.map { y -> PairHue.of(FaceAxes(x, y)) } }
        hues.forEach { assertTrue(it >= 0f && it < 1f) }
        assertTrue(hues.toSet().size > hues.size * 9 / 10)
        assertNotEquals(PairHue.of(FaceAxes("energy", "mood")), PairHue.of(FaceAxes("mood", "energy")), 0f)
    }

    @Test
    fun theFrontShowsTheCurrentPair() {
        assertEquals(PairHue.of(face), FaceHues.of(carousel, face)[BoxFace.FRONT.ordinal], 0f)
    }

    @Test
    fun theFaceYouPeekAtHasTheColourOfTheFaceYouLandOn() {
        val hues = FaceHues.of(carousel, face)
        listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            listOf(1, -1).forEach { step ->
                val landed = carousel.turn(face, axis, step)
                assertEquals(PairHue.of(landed), hues[BoxFace.incoming(axis, step).ordinal], 0f)
                assertEquals(PairHue.of(landed), FaceHues.of(carousel, landed)[BoxFace.FRONT.ordinal], 0f)
            }
        }
    }

    @Test
    fun everyBoxFaceGetsAFaceWithTwoDifferentAxes() {
        val faces = FaceHues.faces(carousel, face)
        assertEquals(BoxFace.entries.size, faces.size)
        faces.forEach { assertNotEquals(it.xKey, it.yKey) }
    }
}
