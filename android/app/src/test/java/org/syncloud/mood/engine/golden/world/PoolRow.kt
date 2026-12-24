package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class PoolRow(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val album: String = "",
    val imageUrl: String = "",
    val isrc: String = "",
    val vectorKey: String = "",
    val via: String = "",
    val releaseYear: Int = 0,
    val updatedAt: String = "",
)
