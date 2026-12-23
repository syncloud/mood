package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceSurfacesTest {

    private val carousel = Carousel(DefaultDimensions.ALL)
    private val face = FaceAxes("energy", "electronic")
    private val surfaces = FaceSurfaces.of(carousel, face)

    private fun surface(box: BoxFace): FaceSurface = surfaces.first { it.box == box }

    @Test
    fun frontShowsTheCurrentWords() {
        val front = surface(BoxFace.FRONT)

        assertEquals(face, front.face)
        assertEquals(SideLabelSet(left = "Calm", right = "Energetic", bottom = "Acoustic", top = "Electronic"), front.labels)
        assertEquals(PairHue.of(face), front.hue, 0f)
    }

    @Test
    fun eachNeighbourShowsTheWordsOfTheFaceYouLandOn() {
        listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            listOf(1, -1).forEach { step ->
                val landed = carousel.turn(face, axis, step)
                val incoming = surface(BoxFace.incoming(axis, step))
                assertEquals(landed, incoming.face)
                assertEquals(SideLabels.of(carousel.dimension(landed.xKey), carousel.dimension(landed.yKey)), incoming.labels)
                assertEquals(FaceSurfaces.of(carousel, landed).first { it.box == BoxFace.FRONT }.labels, incoming.labels)
            }
        }
    }

    @Test
    fun swipingLeftBringsTheNextHorizontalAxisWords() {
        val incoming = surface(BoxFace.incoming(DragAxis.HORIZONTAL, -1))

        assertEquals(SideLabelSet(left = "Melancholic", right = "Happy", bottom = "Acoustic", top = "Electronic"), incoming.labels)
    }

    @Test
    fun labelledFacesAreTheFrontThenItsFourNeighbours() {
        val labelled = FaceSurfaces.labelled(surfaces)

        assertEquals(5, labelled.size)
        assertEquals(BoxFace.FRONT, labelled.first().box)
        assertEquals(setOf(BoxFace.FRONT, BoxFace.LEFT, BoxFace.RIGHT, BoxFace.TOP, BoxFace.BOTTOM), labelled.map { it.box }.toSet())
    }

    @Test
    fun everyBoxFaceIsCoveredOnce() {
        assertEquals(BoxFace.entries, surfaces.map { it.box })
    }
}
