package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class LibraryRow(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val isrc: String = "",
    val durationMs: Int = 0,
    val addedAt: String = "",
    val weight: Double = 0.0,
    val releaseYear: Int = 0,
)
