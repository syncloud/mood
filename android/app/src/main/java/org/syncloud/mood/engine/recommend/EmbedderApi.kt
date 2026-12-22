package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.analysis.Embedding

interface EmbedderApi {
    suspend fun embed(previewUrl: String): Embedding
}
