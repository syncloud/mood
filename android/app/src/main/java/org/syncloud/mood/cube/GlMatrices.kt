package org.syncloud.mood.cube

import kotlin.math.cos
import kotlin.math.sin

object GlMatrices {

    fun projection(layout: CubeLayout, width: Float, height: Float, distance: Float, near: Float = NEAR, far: Float = FAR): FloatArray {
        val focal = layout.half * (distance - 1f)
        val a = -(far + near) / (far - near)
        val b = -2f * far * near / (far - near)
        return floatArrayOf(
            2f * focal / width, 0f, 0f, 0f,
            0f, 2f * focal / height, 0f, 0f,
            -(2f * layout.centreX / width - 1f), -(1f - 2f * layout.centreY / height), a, -1f,
            0f, 0f, b, 0f,
        )
    }

    fun view(distance: Float): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, -distance, 1f,
    )

    fun model(axis: DragAxis, angle: Float): FloatArray {
        val c = cos(angle)
        val s = sin(angle)
        return when (axis) {
            DragAxis.HORIZONTAL -> floatArrayOf(
                c, 0f, -s, 0f,
                0f, 1f, 0f, 0f,
                s, 0f, c, 0f,
                0f, 0f, 0f, 1f,
            )
            DragAxis.VERTICAL -> floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, c, s, 0f,
                0f, -s, c, 0f,
                0f, 0f, 0f, 1f,
            )
            DragAxis.NONE -> floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f,
            )
        }
    }

    fun transform(matrix: FloatArray, x: Float, y: Float, z: Float, w: Float): FloatArray = FloatArray(4) { row ->
        matrix[row] * x + matrix[4 + row] * y + matrix[8 + row] * z + matrix[12 + row] * w
    }

    private const val NEAR = 0.5f
    private const val FAR = 20f
}
