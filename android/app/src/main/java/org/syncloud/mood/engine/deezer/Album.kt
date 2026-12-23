package org.syncloud.mood.engine.deezer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Album(
    val id: Long = 0,
    val title: String = "",
    @SerialName("cover_medium") val coverMedium: String = "",
    @SerialName("release_date") val releaseDate: String = "",
)
