package org.syncloud.mood.cube

enum class BoxFace(private val rotation: List<Float>) {
    FRONT(listOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)),
    BACK(listOf(-1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, -1f)),
    LEFT(listOf(0f, 0f, -1f, 0f, 1f, 0f, 1f, 0f, 0f)),
    RIGHT(listOf(0f, 0f, 1f, 0f, 1f, 0f, -1f, 0f, 0f)),
    TOP(listOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, -1f, 0f)),
    BOTTOM(listOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f));

    val normal: Vec3
        get() = fromFront(Vec3(0f, 0f, 1f))

    fun fromFront(v: Vec3): Vec3 = Vec3(
        rotation[0] * v.x + rotation[1] * v.y + rotation[2] * v.z,
        rotation[3] * v.x + rotation[4] * v.y + rotation[5] * v.z,
        rotation[6] * v.x + rotation[7] * v.y + rotation[8] * v.z,
    )

    companion object {
        fun incoming(axis: DragAxis, step: Int): BoxFace = when {
            step == 0 || axis == DragAxis.NONE -> FRONT
            axis == DragAxis.HORIZONTAL -> if (step > 0) LEFT else RIGHT
            else -> if (step > 0) TOP else BOTTOM
        }
    }
}
