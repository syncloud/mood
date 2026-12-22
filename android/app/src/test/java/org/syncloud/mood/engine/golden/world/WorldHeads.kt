package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.analysis.HeadScores
import org.syncloud.mood.engine.cube.HeadsApi

class WorldHeads : HeadsApi {

    override suspend fun heads(vectors: List<FloatArray>): List<HeadScores> = vectors.map { v ->
        HeadScores(
            relaxed = v[0].toDouble(),
            aggressive = v[1].toDouble(),
            happy = v[2].toDouble(),
            sad = v[3].toDouble(),
            danceability = v[4].toDouble(),
            acoustic = v[5].toDouble(),
            electronic = v[6].toDouble(),
            instrumental = v[7].toDouble(),
        )
    }
}
