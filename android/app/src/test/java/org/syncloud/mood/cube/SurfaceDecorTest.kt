package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurfaceDecorTest {

    private val carousel = Carousel(DefaultDimensions.ALL)
    private val chosenFace = FaceAxes("energy", "mood")
    private val choice = FaceChoice(chosenFace, PlatePoint(0.3f, 0.8f))

    @Test
    fun onlyTheChosenPairCarriesTheMark() {
        val marks = SurfaceDecor.marks(FaceSurfaces.of(carousel, chosenFace), choice)

        assertEquals(PlatePoint(0.3f, 0.8f), marks[BoxFace.FRONT.ordinal])
        assertEquals(1, marks.count { it != null })
    }

    @Test
    fun noChoiceMeansNoMark() {
        assertEquals(List(6) { null }, SurfaceDecor.marks(FaceSurfaces.of(carousel, chosenFace), null))
    }

    @Test
    fun theMarkFollowsItsFaceThroughTurns() {
        listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            listOf(1, -1).forEach { step ->
                val away = carousel.turn(chosenFace, axis, -step)
                val surfaces = FaceSurfaces.of(carousel, away)
                val marks = SurfaceDecor.marks(surfaces, choice)
                val carrier = surfaces.first { it.face == chosenFace }
                assertEquals(BoxFace.incoming(axis, step), carrier.box)
                assertEquals(PlatePoint(0.3f, 0.8f), marks[carrier.box.ordinal])
                assertNull(marks[BoxFace.FRONT.ordinal])
            }
        }
    }

    @Test
    fun theMarkStaysWhenTheChosenFaceIsNotNearby() {
        val far = FaceAxes("era", "obscurity")

        assertEquals(List(6) { null }, SurfaceDecor.marks(FaceSurfaces.of(carousel, far), choice))
    }

    @Test
    fun theRippleOnlyShowsOnTheFaceThatWasTapped() {
        val surfaces = FaceSurfaces.of(carousel, chosenFace)
        val ripple = FaceRipple(chosenFace, PlatePoint(0.5f, 0.5f), 0.2f)

        assertEquals(ripple, SurfaceDecor.ripple(surfaces.first { it.box == BoxFace.FRONT }, ripple))
        surfaces.filter { it.box != BoxFace.FRONT }.forEach { assertNull(SurfaceDecor.ripple(it, ripple)) }
    }
}
