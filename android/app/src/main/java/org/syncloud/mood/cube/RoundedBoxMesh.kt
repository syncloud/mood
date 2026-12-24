package org.syncloud.mood.cube

import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.math.tan

class RoundedBoxMesh(
    private val radius: Float = DEFAULT_RADIUS,
    private val bevelSegments: Int = DEFAULT_BEVEL_SEGMENTS,
    private val flatSegments: Int = DEFAULT_FLAT_SEGMENTS,
) {

    val samples: List<Float> = run {
        val inner = 1f - radius
        val bevel = (0..bevelSegments).map { k ->
            val angle = (PI / 4 * (bevelSegments - k) / bevelSegments).toFloat()
            if (k == 0) -1f else -inner - radius * tan(angle)
        }
        val flat = (1 until flatSegments).map { m -> -inner + 2f * inner * m / flatSegments }
        bevel + flat + bevel.reversed().map { -it }
    }

    fun build(): MeshData {
        val n = samples.size
        val vertices = FloatArray(BoxFace.entries.size * n * n * MeshData.STRIDE)
        val indices = ShortArray(BoxFace.entries.size * (n - 1) * (n - 1) * 6)
        var v = 0
        var i = 0
        BoxFace.entries.forEachIndexed { faceIndex, face ->
            val base = faceIndex * n * n
            for (row in 0 until n) {
                for (col in 0 until n) {
                    val fx = samples[col]
                    val fy = samples[row]
                    val rounded = round(Vec3(fx, fy, 1f))
                    val position = face.fromFront(rounded.first)
                    val normal = face.fromFront(rounded.second)
                    vertices[v++] = position.x
                    vertices[v++] = position.y
                    vertices[v++] = position.z
                    vertices[v++] = normal.x
                    vertices[v++] = normal.y
                    vertices[v++] = normal.z
                    vertices[v++] = (fx + 1f) / 2f
                    vertices[v++] = (fy + 1f) / 2f
                    vertices[v++] = faceIndex.toFloat()
                }
            }
            for (row in 0 until n - 1) {
                for (col in 0 until n - 1) {
                    val a = base + row * n + col
                    val b = a + 1
                    val c = a + n
                    val d = c + 1
                    indices[i++] = a.toShort()
                    indices[i++] = b.toShort()
                    indices[i++] = d.toShort()
                    indices[i++] = a.toShort()
                    indices[i++] = d.toShort()
                    indices[i++] = c.toShort()
                }
            }
        }
        return MeshData(vertices, indices)
    }

    fun surface(fx: Float, fy: Float): Vec3 = round(Vec3(fx, fy, 1f)).first

    private fun round(cube: Vec3): Pair<Vec3, Vec3> {
        val inner = 1f - radius
        val cx = cube.x.coerceIn(-inner, inner)
        val cy = cube.y.coerceIn(-inner, inner)
        val cz = cube.z.coerceIn(-inner, inner)
        val dx = cube.x - cx
        val dy = cube.y - cy
        val dz = cube.z - cz
        val length = sqrt(dx * dx + dy * dy + dz * dz)
        val normal = Vec3(dx / length, dy / length, dz / length)
        return Vec3(cx + normal.x * radius, cy + normal.y * radius, cz + normal.z * radius) to normal
    }

    companion object {
        const val DEFAULT_RADIUS = 0.12f
        const val DEFAULT_BEVEL_SEGMENTS = 8
        const val DEFAULT_FLAT_SEGMENTS = 4
    }
}
