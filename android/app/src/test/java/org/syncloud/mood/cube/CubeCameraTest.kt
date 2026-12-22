package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeCameraTest {

    private val layout = CubeLayout(centreX = 500f, centreY = 1000f, half = 400f)

    @Test
    fun settledPanelFillsTheLayoutSquare() {
        val camera = CubeCamera(layout)

        val topLeft = camera.project(Vec3(-1f, 1f, 1f), 0f)
        val bottomRight = camera.project(Vec3(1f, -1f, 1f), 0f)

        assertEquals(layout.left, topLeft.x, 0.01f)
        assertEquals(layout.top, topLeft.y, 0.01f)
        assertEquals(layout.right, bottomRight.x, 0.01f)
        assertEquals(layout.bottom, bottomRight.y, 0.01f)
    }

    @Test
    fun rightDragMovesThePanelRight() {
        val camera = CubeCamera(layout, DragAxis.HORIZONTAL)

        assertTrue(camera.project(Vec3(0f, 0f, 1f), 0.4f).x > layout.centreX)
    }

    @Test
    fun downDragMovesThePanelDown() {
        val camera = CubeCamera(layout, DragAxis.VERTICAL)

        assertTrue(camera.project(Vec3(0f, 0f, 1f), 0.4f).y > layout.centreY)
    }

}
