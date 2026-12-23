package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistPage(
    val items: List<Playlist> = emptyList(),
    val next: String = "",
)
