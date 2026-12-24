package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class TrackPage(
    val items: List<Track> = emptyList(),
    val next: String = "",
    val total: Int = 0,
)
