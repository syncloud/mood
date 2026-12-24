package org.syncloud.mood.engine.model

import java.time.Instant

data class PoolTrack(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val album: String = "",
    val imageUrl: String = "",
    val isrc: String = "",
    val vectorKey: String = "",
    val via: String = "",
    val releaseYear: Int = 0,
    val updatedAt: Instant = Instant.EPOCH,
)
