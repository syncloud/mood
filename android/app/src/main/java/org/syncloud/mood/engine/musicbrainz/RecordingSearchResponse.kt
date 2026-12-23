package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.Serializable

@Serializable
data class RecordingSearchResponse(
    val recordings: List<Recording> = emptyList(),
)
