package org.syncloud.mood.engine.vector

import java.nio.ByteBuffer
import java.nio.ByteOrder

object HalfCodec {

    fun encode(vector: FloatArray): ByteArray {
        val buffer = ByteBuffer.allocate(vector.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (x in vector) buffer.putShort(Float16.bits(x).toShort())
        return buffer.array()
    }

    fun decode(bytes: ByteArray): FloatArray {
        require(bytes.size % 2 == 0) { "float16 vector blob length is not a multiple of 2" }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(bytes.size / 2) { Float16.value(buffer.getShort(it * 2).toInt() and 0xffff) }
    }
}
