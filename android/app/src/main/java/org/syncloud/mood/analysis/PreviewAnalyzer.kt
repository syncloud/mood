package org.syncloud.mood.analysis

import org.syncloud.mood.analysis.AnalysisSpec.EMBEDDING_SIZE
import org.syncloud.mood.engine.analysis.Analyzer

class PreviewAnalyzer(private val loader: ModelLoader, private val decoder: AudioDecoder) : Analyzer, AutoCloseable {

    private val lock = Any()

    @Volatile
    private var loaded: EmbeddingPipeline? = null

    override fun embed(mp3: ByteArray): FloatArray {
        val audio = decoder.decode(mp3)
        return pipeline().embed(audio.mono, audio.sampleRate)
    }

    override fun heads(vector: FloatArray): FloatArray {
        require(vector.size == EMBEDDING_SIZE) { "expected $EMBEDDING_SIZE float32 values, got ${vector.size}" }
        return pipeline().heads(vector)
    }

    fun load() {
        pipeline()
    }

    override fun close() {
        synchronized(lock) {
            loaded?.close()
            loaded = null
        }
    }

    private fun pipeline(): EmbeddingPipeline =
        loaded ?: synchronized(lock) {
            loaded ?: loader.pipeline().also { loaded = it }
        }
}
