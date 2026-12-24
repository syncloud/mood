package org.syncloud.mood.analysis

import org.syncloud.mood.analysis.AnalysisSpec.BANDS
import org.syncloud.mood.analysis.AnalysisSpec.FRAME_SIZE
import org.syncloud.mood.analysis.AnalysisSpec.HOP_SIZE
import org.syncloud.mood.analysis.AnalysisSpec.PATCH_FRAMES
import org.syncloud.mood.analysis.AnalysisSpec.PATCH_HOP
import kotlin.math.ceil
import kotlin.math.floor

object Patches {

    fun count(samples: Int): Int {
        val hops = ((samples.toFloat().toDouble() - FRAME_SIZE / 2.0) / HOP_SIZE.toFloat()).toFloat()
        val frames = 1 + ceil(hops).toInt()
        val patchHops = (frames.toFloat() - PATCH_FRAMES.toFloat()) / PATCH_HOP.toFloat()
        return 1 + floor(patchHops).toInt()
    }

    fun framesNeeded(count: Int): Int = (count - 1) * PATCH_HOP + PATCH_FRAMES

    fun extract(mel: FloatArray, count: Int): FloatArray {
        val size = PATCH_FRAMES * BANDS
        require(mel.size >= framesNeeded(count) * BANDS) { "not enough mel frames for $count patches" }
        val out = FloatArray(count * size)
        for (p in 0 until count) {
            System.arraycopy(mel, p * PATCH_HOP * BANDS, out, p * size, size)
        }
        return out
    }
}
