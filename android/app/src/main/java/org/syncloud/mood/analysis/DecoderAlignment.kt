package org.syncloud.mood.analysis

import kotlin.math.max
import kotlin.math.min

class DecoderAlignment(private val decoderDelay: Int = AnalysisSpec.MP3_DECODER_DELAY) {

    fun align(decoded: FloatArray, encoderDelay: Int?, encoderPadding: Int?): FloatArray {
        val total = decoded.size
        if (encoderDelay == null && encoderPadding == null) {
            val kept = max(0, total - decoderDelay)
            return FloatArray(decoderDelay + kept).also { System.arraycopy(decoded, 0, it, decoderDelay, kept) }
        }
        val start = min(total, encoderDelay ?: 0)
        val end = max(start, min(total - decoderDelay, total - (encoderPadding ?: 0)))
        return decoded.copyOfRange(start, end)
    }
}
