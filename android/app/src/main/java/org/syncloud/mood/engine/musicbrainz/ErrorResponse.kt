package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(
    val error: String = "",
)
