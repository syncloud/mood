package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class BoxFaceTest {

    private val camera = CubeCamera(CubeLayout(500f, 1000f, 400f))

    @Test
    fun normalsPointOutOfEachFace() {
        assertEquals(Vec3(0f, 0f, 1f), BoxFace.FRONT.normal)
        assertEquals(Vec3(0f, 0f, -1f), BoxFace.BACK.normal)
        assertEquals(Vec3(-1f, 0f, 0f), BoxFace.LEFT.normal)
        assertEquals(Vec3(1f, 0f, 0f), BoxFace.RIGHT.normal)
        assertEquals(Vec3(0f, 1f, 0f), BoxFace.TOP.normal)
        assertEquals(Vec3(0f, -1f, 0f), BoxFace.BOTTOM.normal)
    }

    @Test
    fun incomingFaceIsTheOneATurnBringsToTheFront() {
        listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            listOf(1, -1).forEach { step ->
                val turned = camera.copy(axis = axis).rotate(BoxFace.incoming(axis, step).normal, step * CubeGesture.QUARTER_TURN)
                assertEquals(0f, turned.x, 0.0001f)
                assertEquals(0f, turned.y, 0.0001f)
                assertEquals(1f, turned.z, 0.0001f)
            }
        }
    }

    @Test
    fun aTurnedFaceShowsItsPatternTheSameWayUpAsTheFront() {
        listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            listOf(1, -1).forEach { step ->
                val face = BoxFace.incoming(axis, step)
                val turned = camera.copy(axis = axis)
                val corner = turned.rotate(face.fromFront(Vec3(0.5f, -0.25f, 1f)), step * CubeGesture.QUARTER_TURN)
                assertEquals(0.5f, corner.x, 0.0001f)
                assertEquals(-0.25f, corner.y, 0.0001f)
                assertEquals(1f, corner.z, 0.0001f)
            }
        }
    }
}
