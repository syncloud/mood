package org.syncloud.mood.engine.recommend

data class Seed(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val isrc: String = "",
    val durationMs: Int = 0,
    val weight: Double = 0.0,
) {
    fun label(): String = "'$name' by $artist"
}
