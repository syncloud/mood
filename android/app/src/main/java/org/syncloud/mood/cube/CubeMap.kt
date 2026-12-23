package org.syncloud.mood.cube

class CubeMap(private val carousel: Carousel) {

    val keys: List<String> = carousel.dimensions.map { it.key }

    val size: Int
        get() = keys.size

    val headers: List<String> = keys.map { DefaultDimensions.shortName(it) }

    fun cell(face: FaceAxes): MapCell = MapCell(keys.indexOf(face.xKey), keys.indexOf(face.yKey))

    fun motion(from: FaceAxes, to: FaceAxes): MapMotion = MapMotion(
        columns = steps(from.xKey, to.xKey, from.yKey),
        rows = steps(from.yKey, to.yKey, from.xKey),
    )

    private fun steps(from: String, to: String, skip: String): Int {
        val a = keys.indexOf(from)
        val b = keys.indexOf(to)
        if (a < 0 || b < 0 || a == b) return 0
        return when (to) {
            carousel.next(from, skip) -> ((b - a) % size + size) % size
            carousel.previous(from, skip) -> -(((a - b) % size + size) % size)
            else -> b - a
        }
    }
}
