package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.analysis.EmbedException
import org.syncloud.mood.engine.analysis.Embedding

class FakeEmbedder(val vectors: MutableMap<String, FloatArray> = mutableMapOf()) : EmbedderApi {

    private val lock = Any()

    @Volatile
    var onEmbed: (() -> Unit)? = null

    var calls = 0
        private set

    override suspend fun embed(previewUrl: String): Embedding {
        onEmbed?.invoke()
        synchronized(lock) {
            calls++
            val v = vectors[previewUrl] ?: throw EmbedException(true, "cannot decode audio")
            return Embedding(v, "test-model")
        }
    }
}
