package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.analysis.HeadScores

class FakeHeads : HeadsApi {

    var calls = 0
        private set
    val batches = mutableListOf<Int>()

    override suspend fun heads(vectors: List<FloatArray>): List<HeadScores> {
        calls++
        batches += vectors.size
        return vectors.map { v ->
            val energy = v[0].toDouble()
            val mood = v[1].toDouble()
            val sound = v[2].toDouble()
            HeadScores(
                relaxed = 1 - energy,
                aggressive = energy,
                danceability = energy,
                happy = mood,
                sad = 1 - mood,
                acoustic = 1 - sound,
                electronic = sound,
                instrumental = sound,
            )
        }
    }
}
