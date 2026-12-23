package org.syncloud.mood.cube

import kotlin.math.cos
import kotlin.math.sin

data class CubeCamera(
    val layout: CubeLayout,
    val axis: DragAxis = DragAxis.NONE,
    val distance: Float = DEFAULT_DISTANCE,
) {

    private val focal: Float
        get() = layout.half * (distance - 1f) / distance

    fun rotate(point: Vec3, angle: Float): Vec3 {
        val c = cos(angle)
        val s = sin(angle)
        return when (axis) {
            DragAxis.HORIZONTAL -> Vec3(point.x * c + point.z * s, point.y, -point.x * s + point.z * c)
            DragAxis.VERTICAL -> Vec3(point.x, point.y * c - point.z * s, point.y * s + point.z * c)
            DragAxis.NONE -> point
        }
    }

    fun project(point: Vec3, angle: Float): ProjectedPoint {
        val view = rotate(point, angle)
        val depth = (distance - view.z).coerceAtLeast(MIN_DEPTH)
        val perspective = distance / depth
        return ProjectedPoint(
            x = layout.centreX + view.x * focal * perspective,
            y = layout.centreY - view.y * focal * perspective,
            depth = depth,
            scale = perspective,
        )
    }

    companion object {
        const val DEFAULT_DISTANCE = 6f
        private const val MIN_DEPTH = 0.1f
    }
}
