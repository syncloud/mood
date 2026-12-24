package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ExclusionsCase(
    val tracks: List<ExcludedTrack> = emptyList(),
    val candidates: List<CandidateCheck> = emptyList(),
    val spotifyTracks: List<SpotifyTrackCheck> = emptyList(),
)
