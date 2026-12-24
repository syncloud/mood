package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.musicbrainz.Recording

@Serializable
data class OriginalYearCase(
    val byIsrc: List<Recording> = emptyList(),
    val found: List<Recording> = emptyList(),
    val artist: String = "",
    val title: String = "",
    val year: Int = 0,
)
