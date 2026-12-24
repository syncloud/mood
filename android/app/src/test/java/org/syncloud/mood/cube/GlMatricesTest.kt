package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlMatricesTest {

    private val width = 1220f
    private val height = 2712f
    private val layout = CubeLayout(centreX = 610f, centreY = 1300f, half = 560f)
    private val distance = CubeCamera.DEFAULT_DISTANCE

    @Test
    fun glProjectionLandsWhereTheCameraSays() {
        val projection = GlMatrices.projection(layout, width, height, distance)
        val view = GlMatrices.view(distance)
        listOf(DragAxis.NONE, DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            listOf(0f, 0.4f, -1.1f).forEach { angle ->
                val camera = CubeCamera(layout, axis, distance)
                val model = GlMatrices.model(axis, angle)
                listOf(Vec3(1f, 1f, 1f), Vec3(-0.7f, 0.2f, 1f), Vec3(0.3f, -1f, -0.5f)).forEach { point ->
                    val world = GlMatrices.transform(model, point.x, point.y, point.z, 1f)
                    val eye = GlMatrices.transform(view, world[0], world[1], world[2], world[3])
                    val clip = GlMatrices.transform(projection, eye[0], eye[1], eye[2], eye[3])
                    val screenX = (clip[0] / clip[3] + 1f) / 2f * width
                    val screenY = (1f - clip[1] / clip[3]) / 2f * height
                    val expected = camera.project(point, angle)
                    assertEquals(expected.x, screenX, 0.05f)
                    assertEquals(expected.y, screenY, 0.05f)
                    assertTrue(clip[2] / clip[3] > -1f && clip[2] / clip[3] < 1f)
                }
            }
        }
    }

    @Test
    fun modelRotationMatchesTheCamera() {
        listOf(DragAxis.HORIZONTAL, DragAxis.VERTICAL).forEach { axis ->
            val camera = CubeCamera(layout, axis)
            val point = Vec3(0.2f, -0.6f, 0.9f)
            val rotated = GlMatrices.transform(GlMatrices.model(axis, 0.7f), point.x, point.y, point.z, 0f)
            val expected = camera.rotate(point, 0.7f)
            assertEquals(expected.x, rotated[0], 0.0001f)
            assertEquals(expected.y, rotated[1], 0.0001f)
            assertEquals(expected.z, rotated[2], 0.0001f)
        }
    }
}
