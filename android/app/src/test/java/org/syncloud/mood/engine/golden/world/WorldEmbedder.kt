package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.analysis.EmbedException
import org.syncloud.mood.engine.analysis.Embedding
import org.syncloud.mood.engine.recommend.EmbedderApi
import java.util.concurrent.atomic.AtomicInteger

class WorldEmbedder(private val world: RunWorld) : EmbedderApi {

    val calls = AtomicInteger()

    override suspend fun embed(previewUrl: String): Embedding {
        calls.incrementAndGet()
        val preview = world.previews.firstOrNull { it.url == previewUrl } ?: throw EmbedException(true, "cannot decode audio")
        return Embedding(preview.vector.toFloatArray(), "test-model")
    }
}
