package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.deezer.Track as DeezerTrack

@Serializable
data class TrackSearch(
    val artist: String = "",
    val title: String = "",
    val tracks: List<DeezerTrack> = emptyList(),
)
