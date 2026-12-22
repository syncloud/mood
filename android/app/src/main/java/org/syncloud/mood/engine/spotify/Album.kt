package org.syncloud.mood.engine.spotify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Album(
    val id: String = "",
    val name: String = "",
    val images: List<Image> = emptyList(),
    @SerialName("release_date") val releaseDate: String = "",
)
