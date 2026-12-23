package org.syncloud.mood.engine.deezer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Artist(
    val id: Long = 0,
    val name: String = "",
    @SerialName("nb_fan") val nbFan: Int = 0,
)
