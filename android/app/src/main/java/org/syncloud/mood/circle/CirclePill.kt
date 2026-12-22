package org.syncloud.mood.circle

import kotlin.math.cos
import kotlin.math.sin

data class CirclePill(
    val text: String,
    val centreX: Float,
    val centreY: Float,
    val width: Float,
    val height: Float,
    val padX: Float,
    val padY: Float,
    val scale: Float = 1f,
) {
    fun corners(tilt: Float): List<CirclePoint> {
        val tx = cos(tilt)
        val ty = -sin(tilt)
        val nx = sin(tilt)
        val ny = cos(tilt)
        return listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f).map { (a, b) ->
            CirclePoint(
                centreX + a * width / 2f * tx + b * height / 2f * nx,
                centreY + a * width / 2f * ty + b * height / 2f * ny,
            )
        }
    }

    fun contains(tilt: Float, x: Float, y: Float): Boolean {
        val dx = x - centreX
        val dy = y - centreY
        val u = dx * cos(tilt) - dy * sin(tilt)
        val v = dx * sin(tilt) + dy * cos(tilt)
        return u >= -width / 2f && u <= width / 2f && v >= -height / 2f && v <= height / 2f
    }
}
