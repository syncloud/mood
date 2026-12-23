package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.deezer.Track as DeezerTrack

@Serializable
data class IsrcTrack(
    val isrc: String = "",
    val track: DeezerTrack = DeezerTrack(),
)
