package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.deezer.Track as DeezerTrack

@Serializable
data class CandidateAdd(
    val artist: String = "",
    val title: String = "",
    val mbid: String = "",
    val via: String = "",
    val seed: String = "",
    val weight: Double = 0.0,
    val deezer: DeezerTrack? = null,
)
