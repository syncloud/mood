package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.spotify.Track as SpotifyTrack

@Serializable
data class SpotifyBestCase(
    val tracks: List<SpotifyTrack> = emptyList(),
    val title: String = "",
    val artist: String = "",
    val durationMs: Int = 0,
    val found: Boolean = false,
    val uri: String = "",
)
