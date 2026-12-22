package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class Artist(
    val id: String = "",
    val uri: String = "",
    val name: String = "",
    val genres: List<String> = emptyList(),
)
