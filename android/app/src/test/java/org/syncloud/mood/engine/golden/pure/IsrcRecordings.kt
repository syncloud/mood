package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.musicbrainz.Recording

@Serializable
data class IsrcRecordings(
    val isrc: String = "",
    val recordings: List<Recording> = emptyList(),
)
