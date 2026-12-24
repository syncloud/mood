package org.syncloud.mood.engine.deezer

import kotlinx.serialization.Serializable

@Serializable
data class ArtistList(
    val data: List<Artist> = emptyList(),
    val total: Int = 0,
)
