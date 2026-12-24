package org.syncloud.mood.circle

import org.syncloud.mood.cube.TextExtent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

data class CircleLayout(
    val centreX: Float,
    val centreY: Float,
    val radiusX: Float,
    val radiusY: Float,
    val rotation: Float,
    val tilt: Float,
    val nodes: List<CircleNode>,
    val points: List<CirclePoint>,
    val pills: List<CirclePill>,
    val hitScale: List<Float> = List(nodes.size) { 1f },
    val style: CirclePillStyle = CirclePillStyle(),
    val extents: List<TextExtent> = emptyList(),
    val sides: List<CirclePoint> = emptyList(),
) {
    val centreRadius: Float
        get() = CENTRE_FRACTION * min(radiusX, radiusY)

    fun point(node: CircleNode): CirclePoint = points[node.index]

    fun pill(node: CircleNode): CirclePill = pills[node.index]

    fun inCentre(x: Float, y: Float): Boolean = hypot(x - centreX, y - centreY) <= centreRadius

    fun rho(x: Float, y: Float): Float {
        if (radiusX <= 0f || radiusY <= 0f) return 0f
        val u = (x - centreX) / radiusX
        val v = (y - centreY) / radiusY
        return sqrt(u * u + v * v)
    }

    fun fingerAngle(x: Float, y: Float): Float = atan2((y - centreY) / radiusY, (x - centreX) / radiusX)

    fun restAngle(node: CircleNode): Float = angle(node.index, nodes.size, rotation)

    fun warped(fisheye: Fisheye, finger: Float, strength: Float): CircleLayout {
        if (strength <= 0f || extents.isEmpty()) return this
        val angles = nodes.map { fisheye.warp(restAngle(it), finger, strength) }
        val gains = nodes.map { fisheye.gain(restAngle(it), finger, strength) }
        val scales = gains.map { min(1f, it).let { g -> g * g } }
        val rebuilt = place(nodes, extents, centreX, centreY, radiusX, radiusY, rotation, tilt, style, angles, scales, sides)
        return rebuilt.copy(hitScale = gains.map { maxOf(1f, 1f + HIT_GROWTH * (it - 1f)) })
    }

    fun overlapping(spacing: Float): List<Pair<CirclePill, CirclePill>> {
        val boxes = pills.map { frame(it) }
        val result = mutableListOf<Pair<CirclePill, CirclePill>>()
        for (i in boxes.indices) {
            for (j in i + 1 until boxes.size) {
                val a = boxes[i]
                val b = boxes[j]
                val apart = a[1] + spacing <= b[0] || b[1] + spacing <= a[0] || a[3] + spacing <= b[2] || b[3] + spacing <= a[2]
                if (!apart) result += pills[i] to pills[j]
            }
        }
        return result
    }

    fun covered(clearance: Float): List<Pair<CirclePill, CircleNode>> {
        val result = mutableListOf<Pair<CirclePill, CircleNode>>()
        pills.forEach { pill ->
            val box = frame(pill)
            nodes.forEach { node ->
                val p = point(node)
                val u = p.x * cos(tilt) - p.y * sin(tilt)
                val v = p.x * sin(tilt) + p.y * cos(tilt)
                val du = maxOf(box[0] - u, 0f, u - box[1])
                val dv = maxOf(box[2] - v, 0f, v - box[3])
                if (hypot(du, dv) < clearance) result += pill to node
            }
        }
        return result
    }

    fun onScreen(left: Float, top: Float, right: Float, bottom: Float): Boolean =
        pills.all { pill -> pill.corners(tilt).all { it.x >= left && it.x <= right && it.y >= top && it.y <= bottom } }

    private fun frame(pill: CirclePill): FloatArray {
        val u = pill.centreX * cos(tilt) - pill.centreY * sin(tilt)
        val v = pill.centreX * sin(tilt) + pill.centreY * cos(tilt)
        return floatArrayOf(u - pill.width / 2f, u + pill.width / 2f, v - pill.height / 2f, v + pill.height / 2f)
    }

    companion object {
        const val CENTRE_FRACTION = 0.28f
        const val DEFAULT_TILT = (PI / 6).toFloat()
        private const val HIT_GROWTH = 0.5f
        private const val ROTATION_STEPS = 72
        private const val SEARCH_STEPS = 18
        private const val SHRINK_STEPS = 24
        private const val SHRINK_FACTOR = 0.98f
        private const val FINGER_SAMPLES = 72
        private const val VERIFY_SAMPLES = 720
        private val ASPECTS = listOf(1f, 1.1f, 1.2f, 1.3f, 1.45f, 1.6f)

        fun fit(
            nodes: List<CircleNode>,
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            style: CirclePillStyle,
            clearance: Float,
            spacing: Float,
            measure: (String) -> TextExtent,
            fisheye: Fisheye = Fisheye(),
            tilt: Float = DEFAULT_TILT,
        ): CircleLayout {
            val centreX = (left + right) / 2f
            val centreY = (top + bottom) / 2f
            val extents = nodes.map { measure(it.label) }
            fun build(radius: Float, aspect: Float, rotation: Float): CircleLayout {
                val angles = nodes.map { angle(it.index, nodes.size, rotation) }
                val ones = List(nodes.size) { 1f }
                return place(nodes, extents, centreX, centreY, radius, radius * aspect, rotation, tilt, style, angles, ones, emptyList())
            }
            fun clean(layout: CircleLayout): Int =
                layout.overlapping(spacing).size +
                    layout.covered(clearance).size +
                    if (layout.onScreen(left, top, right, bottom)) 0 else 1
            fun stable(layout: CircleLayout, samples: Int): Boolean = (0 until samples).all { k ->
                val finger = (2.0 * PI * k / samples).toFloat()
                clean(layout.warped(fisheye, finger, fisheye.maxStrength)) == 0
            }
            fun steady(layout: CircleLayout): Boolean =
                clean(layout) == 0 && stable(layout, FINGER_SAMPLES) && stable(layout, VERIFY_SAMPLES)
            val candidates = ASPECTS.flatMap { aspect ->
                (0 until ROTATION_STEPS).map { step ->
                    val rotation = (2.0 * PI * step / ROTATION_STEPS).toFloat()
                    var low = 0f
                    var high = min((right - left) / 2f, (bottom - top) / 2f / aspect)
                    repeat(SEARCH_STEPS) {
                        val middle = (low + high) / 2f
                        if (build(middle, aspect, rotation).onScreen(left, top, right, bottom)) low = middle else high = middle
                    }
                    Triple(low, aspect, rotation)
                }
            }.sortedByDescending { it.first }
            var best: CircleLayout? = null
            for ((radius, aspect, rotation) in candidates) {
                if (best != null && radius <= best.radiusX) break
                var r = radius
                repeat(SHRINK_STEPS) {
                    if (best == null || r > best!!.radiusX) {
                        val layout = build(r, aspect, rotation)
                        if (steady(layout)) {
                            best = layout
                            return@repeat
                        }
                    }
                    r *= SHRINK_FACTOR
                }
            }
            best?.let { return it }
            return candidates
                .map { (radius, aspect, rotation) -> build(radius, aspect, rotation) }
                .minWith(compareBy<CircleLayout> { clean(it) }.thenByDescending { it.radiusX })
        }

        fun angle(index: Int, count: Int, rotation: Float): Float = (-PI / 2 + rotation + 2.0 * PI * index / count).toFloat()

        private fun place(
            nodes: List<CircleNode>,
            extents: List<TextExtent>,
            centreX: Float,
            centreY: Float,
            radiusX: Float,
            radiusY: Float,
            rotation: Float,
            tilt: Float,
            style: CirclePillStyle,
            angles: List<Float>,
            scales: List<Float>,
            frozen: List<CirclePoint>,
        ): CircleLayout {
            val tx = cos(tilt)
            val ty = -sin(tilt)
            val nx = sin(tilt)
            val ny = cos(tilt)
            val points = angles.map { a -> CirclePoint(centreX + radiusX * cos(a), centreY + radiusY * sin(a)) }
            val sides = frozen.ifEmpty {
                points.map { p ->
                    val dx = p.x - centreX
                    val dy = p.y - centreY
                    val length = hypot(dx, dy).takeIf { it > 0f } ?: 1f
                    CirclePoint(side((dx * tx + dy * ty) / length), side((dx * nx + dy * ny) / length))
                }
            }
            val pills = nodes.map { node ->
                val p = points[node.index]
                val dx = p.x - centreX
                val dy = p.y - centreY
                val length = hypot(dx, dy).takeIf { it > 0f } ?: 1f
                val scale = scales[node.index]
                val extent = extents[node.index]
                val padX = style.padX * scale
                val padY = style.padY * scale
                val width = extent.width * scale + 2f * padX
                val height = extent.height * scale + 2f * padY
                val anchorX = p.x + style.gap * dx / length
                val anchorY = p.y + style.gap * dy / length
                val side = sides[node.index]
                CirclePill(
                    text = node.label,
                    centreX = anchorX + side.x * width / 2f * tx + side.y * height / 2f * nx,
                    centreY = anchorY + side.x * width / 2f * ty + side.y * height / 2f * ny,
                    width = width,
                    height = height,
                    padX = padX,
                    padY = padY,
                    scale = scale,
                )
            }
            return CircleLayout(centreX, centreY, radiusX, radiusY, rotation, tilt, nodes, points, pills, style = style, extents = extents, sides = sides)
        }

        private fun side(value: Float): Float = if (abs(value) < 1e-4f) 1f else sign(value)
    }
}
