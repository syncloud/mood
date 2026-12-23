package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeMapTest {

    private val carousel = Carousel(DefaultDimensions.ALL)
    private val map = CubeMap(carousel)
    private val keys = DefaultDimensions.ALL.map { it.key }

    private fun allFaces(): List<FaceAxes> = keys.flatMap { x -> keys.filter { it != x }.map { y -> FaceAxes(x, y) } }

    @Test
    fun headersUseShortCapitalNamesInCarouselOrder() {
        assertEquals(listOf("ENERGY", "MOOD", "DISCOVERY", "SOUND", "VOCALS", "POPULARITY", "ERA"), map.headers)
        assertEquals(7, map.size)
    }

    @Test
    fun cellIsColumnForTheBottomAxisAndRowForTheSideAxis() {
        assertEquals(MapCell(0, 1), map.cell(FaceAxes("energy", "mood")))
        assertEquals(MapCell(6, 3), map.cell(FaceAxes("era", "electronic")))
        allFaces().forEach { face ->
            val cell = map.cell(face)
            assertTrue(cell.column != cell.row)
        }
    }

    @Test
    fun highlightMovesTowardsTheFaceBeingRevealed() {
        allFaces().forEach { face ->
            listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
                listOf(1, -1).forEach { step ->
                    val motion = map.motion(face, carousel.turn(face, axis, step))
                    when (BoxFace.incoming(axis, step)) {
                        BoxFace.RIGHT -> assertTrue(motion.columns > 0 && motion.rows == 0)
                        BoxFace.LEFT -> assertTrue(motion.columns < 0 && motion.rows == 0)
                        BoxFace.BOTTOM -> assertTrue(motion.rows > 0 && motion.columns == 0)
                        BoxFace.TOP -> assertTrue(motion.rows < 0 && motion.columns == 0)
                        else -> throw AssertionError("unexpected incoming face")
                    }
                }
            }
        }
    }

    @Test
    fun highlightLandsOnTheNewCell() {
        allFaces().forEach { face ->
            listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
                listOf(1, -1).forEach { step ->
                    val landed = carousel.turn(face, axis, step)
                    val motion = map.motion(face, landed)
                    val from = map.cell(face)
                    assertEquals(map.cell(landed), MapCell(Math.floorMod(from.column + motion.columns, 7), Math.floorMod(from.row + motion.rows, 7)))
                }
            }
        }
    }

    @Test
    fun wrapsForwardPastTheLastColumn() {
        val motion = map.motion(FaceAxes("era", "mood"), carousel.turn(FaceAxes("era", "mood"), DragAxis.HORIZONTAL, -1))

        assertEquals(MapMotion(1, 0), motion)
    }

    @Test
    fun skipsTheDiagonalInOneGlide() {
        val start = FaceAxes("energy", "mood")

        assertEquals(MapMotion(2, 0), map.motion(start, carousel.turn(start, DragAxis.HORIZONTAL, -1)))
        assertEquals(MapMotion(0, -2), map.motion(FaceAxes("mood", "novelty"), carousel.turn(FaceAxes("mood", "novelty"), DragAxis.VERTICAL, 1)))
    }

    @Test
    fun unrelatedJumpsMoveDirectly() {
        assertEquals(MapMotion(3, 3), map.motion(FaceAxes("energy", "mood"), FaceAxes("electronic", "instrumental")))
        assertEquals(MapMotion(0, 0), map.motion(FaceAxes("energy", "mood"), FaceAxes("energy", "mood")))
    }
}
