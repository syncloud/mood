package org.syncloud.mood.cube

import org.syncloud.mood.engine.cube.Dimension

class Carousel(dimensions: List<Dimension>) {

    val dimensions: List<Dimension> =
        dimensions.filter { it.key.isNotBlank() }.distinctBy { it.key }.takeIf { it.size >= 2 } ?: DefaultDimensions.ALL

    private val keys: List<String> = this.dimensions.map { it.key }

    fun dimension(key: String): Dimension = dimensions.firstOrNull { it.key == key } ?: Dimension(key, key, key)

    fun defaultFace(): FaceAxes {
        val x = if (ENERGY in keys) ENERGY else keys[0]
        val y = if (MOOD in keys && MOOD != x) MOOD else keys.first { it != x }
        return FaceAxes(x, y)
    }

    fun contains(face: FaceAxes): Boolean = face.xKey in keys && face.yKey in keys && face.xKey != face.yKey

    fun turn(face: FaceAxes, axis: DragAxis, step: Int): FaceAxes = when {
        step == 0 -> face
        axis == DragAxis.HORIZONTAL -> face.copy(xKey = cycle(face.xKey, face.yKey, step))
        axis == DragAxis.VERTICAL -> face.copy(yKey = cycle(face.yKey, face.xKey, step))
        else -> face
    }

    fun next(key: String, skip: String): String = walk(key, skip, 1)

    fun previous(key: String, skip: String): String = walk(key, skip, -1)

    private fun cycle(key: String, skip: String, step: Int): String =
        if (step < 0) next(key, skip) else previous(key, skip)

    private fun walk(key: String, skip: String, direction: Int): String {
        val size = keys.size
        val start = keys.indexOf(key).let { if (it < 0) (if (direction > 0) -1 else 0) else it }
        for (k in 1..size) {
            val candidate = keys[((start + direction * k) % size + size) % size]
            if (candidate != skip) return candidate
        }
        return key
    }

    private companion object {
        const val ENERGY = "energy"
        const val MOOD = "mood"
    }
}
