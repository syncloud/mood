package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class ArtistPage(
    val items: List<Artist> = emptyList(),
    val next: String = "",
)
