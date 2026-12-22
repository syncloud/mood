package org.syncloud.mood.analysis

import java.nio.ByteBuffer
import java.nio.ByteOrder

class RawPcm(private val bytes: ByteArray, val sampleRate: Int, private val channels: Int, private val float: Boolean) {

    fun mono(): FloatArray {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.nativeOrder())
        return if (float) {
            val samples = FloatArray(bytes.size / 4)
            buffer.asFloatBuffer().get(samples)
            Downmix.mono(samples, channels)
        } else {
            val samples = ShortArray(bytes.size / 2)
            buffer.asShortBuffer().get(samples)
            Downmix.mono(samples, channels)
        }
    }
}
