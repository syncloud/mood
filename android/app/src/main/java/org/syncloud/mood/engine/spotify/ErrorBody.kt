package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class ErrorBody(
    val error: ErrorDetail = ErrorDetail(),
)
