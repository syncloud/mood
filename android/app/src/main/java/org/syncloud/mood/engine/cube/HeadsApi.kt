package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.analysis.HeadScores

interface HeadsApi {
    suspend fun heads(vectors: List<FloatArray>): List<HeadScores>
}
