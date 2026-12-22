package org.syncloud.mood.engine.deezer

import kotlinx.serialization.Serializable

@Serializable
data class ErrorEnvelope(
    val error: DeezerError? = null,
)
