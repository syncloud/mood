package org.syncloud.mood.previews

import de.sciss.jump3r.lowlevel.LameEncoder
import java.io.ByteArrayOutputStream
import javax.sound.sampled.AudioFormat
import kotlin.math.roundToInt

class Mp3Encoder(private val sampleRate: Int, private val bitrateKbps: Int) {

    fun encode(samples: FloatArray): ByteArray {
        val pcm = ByteArray(samples.size * 2)
        for (n in samples.indices) {
            val value = (samples[n].coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt()
            pcm[2 * n] = value.toByte()
            pcm[2 * n + 1] = (value shr 8).toByte()
        }
        val format = AudioFormat(sampleRate.toFloat(), BITS, 1, true, false)
        val encoder = LameEncoder(format, bitrateKbps, LameEncoder.CHANNEL_MODE_MONO, LameEncoder.QUALITY_LOW, false)
        try {
            val chunk = encoder.pcmBufferSize
            val buffer = ByteArray(chunk + LAME_SLACK)
            val out = ByteArrayOutputStream()
            var offset = 0
            while (offset < pcm.size) {
                val size = minOf(chunk, pcm.size - offset)
                out.write(buffer, 0, encoder.encodeBuffer(pcm, offset, size, buffer))
                offset += size
            }
            out.write(buffer, 0, encoder.encodeFinish(buffer))
            return out.toByteArray()
        } finally {
            encoder.close()
        }
    }

    private companion object {
        const val BITS = 16
        const val LAME_SLACK = 7_200
    }
}
