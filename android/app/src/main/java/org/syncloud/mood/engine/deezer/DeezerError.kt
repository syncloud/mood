package org.syncloud.mood.engine.deezer

import kotlinx.serialization.Serializable

@Serializable
data class DeezerError(
    val type: String = "",
    val message: String = "",
    val code: Int = 0,
)
