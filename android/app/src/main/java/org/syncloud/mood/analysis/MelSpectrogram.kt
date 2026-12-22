package org.syncloud.mood.analysis

import org.syncloud.mood.analysis.AnalysisSpec.BANDS
import org.syncloud.mood.analysis.AnalysisSpec.FRAME_SIZE
import org.syncloud.mood.analysis.AnalysisSpec.HOP_SIZE
import org.syncloud.mood.analysis.AnalysisSpec.MEL_SCALE
import org.syncloud.mood.analysis.AnalysisSpec.MEL_SHIFT
import org.syncloud.mood.analysis.AnalysisSpec.SAMPLE_RATE
import kotlin.math.log10

class MelSpectrogram {

    private val window = HannWindow(FRAME_SIZE).values
    private val fft = RealFft(FRAME_SIZE)
    private val filters = MelFilterBank(BANDS, FRAME_SIZE, SAMPLE_RATE.toFloat())
    private val frame = FloatArray(FRAME_SIZE)
    private val magnitude = FloatArray(FRAME_SIZE / 2 + 1)
    private val bands = FloatArray(BANDS)

    fun frameCount(samples: Int): Int = (samples + HOP_SIZE - 1) / HOP_SIZE + 1

    fun compute(signal: FloatArray, frames: Int = frameCount(signal.size)): FloatArray {
        val out = FloatArray(frames * BANDS)
        for (f in 0 until frames) {
            val start = f * HOP_SIZE - (FRAME_SIZE + 1) / 2
            for (i in 0 until FRAME_SIZE) {
                val s = start + i
                frame[i] = if (s >= 0 && s < signal.size) signal[s] * window[i] else 0f
            }
            fft.magnitude(frame, magnitude)
            filters.apply(magnitude, bands)
            val offset = f * BANDS
            for (b in 0 until BANDS) {
                out[offset + b] = log10((bands[b] * MEL_SCALE + MEL_SHIFT).toDouble()).toFloat()
            }
        }
        return out
    }
}
