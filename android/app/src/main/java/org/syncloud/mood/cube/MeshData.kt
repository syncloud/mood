package org.syncloud.mood.cube

class MeshData(val vertices: FloatArray, val indices: ShortArray) {

    val vertexCount: Int
        get() = vertices.size / STRIDE

    val indicesPerFace: Int
        get() = indices.size / BoxFace.entries.size

    fun position(index: Int): Vec3 = Vec3(vertices[index * STRIDE], vertices[index * STRIDE + 1], vertices[index * STRIDE + 2])

    fun normal(index: Int): Vec3 = Vec3(vertices[index * STRIDE + 3], vertices[index * STRIDE + 4], vertices[index * STRIDE + 5])

    fun u(index: Int): Float = vertices[index * STRIDE + 6]

    fun v(index: Int): Float = vertices[index * STRIDE + 7]

    fun face(index: Int): Int = vertices[index * STRIDE + 8].toInt()

    companion object {
        const val STRIDE = 9
    }
}
