package org.syncloud.mood.engine.model

import java.time.Instant

data class Recommendation(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val album: String = "",
    val imageUrl: String = "",
    val isrc: String = "",
    val score: Double = 0.0,
    val reason: String = "",
    val runId: String = "",
    val position: Int = 0,
    val createdAt: Instant = Instant.EPOCH,
)
