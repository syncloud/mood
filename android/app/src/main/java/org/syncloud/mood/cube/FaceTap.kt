package org.syncloud.mood.cube

import kotlin.math.abs
import kotlin.math.hypot

class FaceTap(
    private val layout: CubeLayout,
    private val mesh: RoundedBoxMesh = RoundedBoxMesh(),
    distance: Float = CubeCamera.DEFAULT_DISTANCE,
) {

    private val camera = CubeCamera(layout, distance = distance)

    fun screenOf(point: PlatePoint): ProjectedPoint =
        camera.project(mesh.surface(point.u * 2f - 1f, point.v * 2f - 1f), 0f)

    fun pointAt(x: Float, y: Float): PlatePoint? {
        if (layout.half <= 0f) return null
        var u = ((x - layout.left) / (2f * layout.half)).coerceIn(0f, 1f)
        var v = ((layout.bottom - y) / (2f * layout.half)).coerceIn(0f, 1f)
        for (iteration in 0 until ITERATIONS) {
            val p = screenOf(PlatePoint(u, v))
            val ex = x - p.x
            val ey = y - p.y
            if (abs(ex) < TOLERANCE_PX && abs(ey) < TOLERANCE_PX) break
            val pu = screenOf(PlatePoint(u + STEP, v))
            val pv = screenOf(PlatePoint(u, v + STEP))
            val a = (pu.x - p.x) / STEP
            val c = (pu.y - p.y) / STEP
            val b = (pv.x - p.x) / STEP
            val d = (pv.y - p.y) / STEP
            val det = a * d - b * c
            if (abs(det) < MIN_DETERMINANT) break
            u = (u + (d * ex - b * ey) / det).coerceIn(0f, 1f)
            v = (v + (-c * ex + a * ey) / det).coerceIn(0f, 1f)
        }
        val landed = screenOf(PlatePoint(u, v))
        return if (hypot(x - landed.x, y - landed.y) <= MAX_ERROR_PX) PlatePoint(u, v) else null
    }

    private companion object {
        const val ITERATIONS = 24
        const val STEP = 0.0005f
        const val TOLERANCE_PX = 0.05f
        const val MIN_DETERMINANT = 1e-3f
        const val MAX_ERROR_PX = 1.5f
    }
}
