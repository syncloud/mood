package org.syncloud.mood.engine.spotify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OAuthErrorBody(
    val error: String = "",
    @SerialName("error_description") val description: String = "",
)
