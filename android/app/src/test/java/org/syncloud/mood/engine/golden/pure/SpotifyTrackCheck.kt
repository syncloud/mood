package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.spotify.Track as SpotifyTrack

@Serializable
data class SpotifyTrackCheck(
    val track: SpotifyTrack = SpotifyTrack(),
    val allowed: Boolean = false,
)
