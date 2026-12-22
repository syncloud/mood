package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class ErrorDetail(
    val status: Int = 0,
    val message: String = "",
    val reason: String = "",
)
