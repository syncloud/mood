package org.syncloud.mood.engine.vector

class VectorFormat(val dimension: Int) {

    val halfBytes: Int = dimension * 2
    val singleBytes: Int = dimension * 4

    fun encode(vector: FloatArray): ByteArray {
        require(vector.size == dimension) { "vector has ${vector.size} values, want $dimension" }
        return HalfCodec.encode(vector)
    }

    fun decode(bytes: ByteArray): FloatArray = when (bytes.size) {
        halfBytes -> HalfCodec.decode(bytes)
        singleBytes -> VectorCodec.decode(bytes)
        else -> throw IllegalArgumentException("vector blob has ${bytes.size} bytes, want $halfBytes (float16) or $singleBytes (float32)")
    }
}
