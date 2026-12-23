package org.syncloud.mood.engine.cube

data class Point(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val album: String = "",
    val imageUrl: String = "",
    val isrc: String = "",
    val vectorKey: String = "",
    val artistKey: String = "",
    val trackKey: String = "",
    val library: Boolean = false,
    val values: Map<String, Double> = emptyMap(),
    val year: Int = 0,
    val modern: Boolean = false,
    val heads: Boolean = false,
    val acoustic: Double = 0.0,
    val electronic: Double = 0.0,
    val audio: Double = 0.0,
)
