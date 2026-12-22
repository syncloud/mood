package org.syncloud.mood.engine.vector

import java.nio.ByteBuffer
import java.nio.ByteOrder

object VectorCodec {

    fun encode(vector: FloatArray): ByteArray {
        val buffer = ByteBuffer.allocate(vector.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (x in vector) buffer.putInt(x.toRawBits())
        return buffer.array()
    }

    fun decode(bytes: ByteArray): FloatArray {
        require(bytes.size % 4 == 0) { "vector blob length is not a multiple of 4" }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(bytes.size / 4) { Float.fromBits(buffer.getInt(it * 4)) }
    }
}
