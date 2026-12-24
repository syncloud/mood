package org.syncloud.mood.analysis

import org.syncloud.mood.analysis.AnalysisSpec.EMBEDDING_SIZE
import org.syncloud.mood.analysis.AnalysisSpec.HEAD_SCALE
import org.syncloud.mood.analysis.AnalysisSpec.MIN_SAMPLES
import org.syncloud.mood.analysis.AnalysisSpec.SAMPLE_RATE
import java.util.Locale

class EmbeddingPipeline(private val effnet: EffnetModel, private val heads: List<HeadModel>) : AutoCloseable {

    fun embed(mono: FloatArray, sampleRate: Int): FloatArray {
        val audio = LinearResampler(sampleRate, SAMPLE_RATE).resample(mono)
        require(audio.size >= MIN_SAMPLES) {
            "audio too short: " + String.format(Locale.ROOT, "%.1f", audio.size.toFloat() / SAMPLE_RATE) + "s"
        }
        val count = Patches.count(audio.size)
        val spectrogram = MelSpectrogram().compute(audio, Patches.framesNeeded(count))
        val embeddings = effnet.embed(Patches.extract(spectrogram, count), count)
        return VectorMath.normalize(VectorMath.meanRows(embeddings, count, EMBEDDING_SIZE))
    }

    fun heads(vector: FloatArray): FloatArray {
        val input = VectorMath.scaled(vector, HEAD_SCALE)
        return FloatArray(heads.size) { heads[it].probability(input) }
    }

    override fun close() {
        heads.forEach { it.close() }
        effnet.close()
    }
}
