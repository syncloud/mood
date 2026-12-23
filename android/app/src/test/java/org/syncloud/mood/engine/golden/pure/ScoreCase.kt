package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ScoreCase(
    val audio: Double = 0.0,
    val votes: Double = 0.0,
    val popularity: Double = 0.0,
    val value: Double = 0.0,
)
