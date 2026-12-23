package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.spotify.Track as SpotifyTrack

@Serializable
data class SpotifyFirstCase(
    val tracks: List<SpotifyTrack> = emptyList(),
    val artist: String = "",
    val found: Boolean = false,
    val uri: String = "",
)
