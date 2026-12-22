package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.Serializable

@Serializable
data class IsrcResponse(
    val isrc: String = "",
    val recordings: List<Recording> = emptyList(),
)
