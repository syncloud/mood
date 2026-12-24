package org.syncloud.mood.engine.listenbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SpotifyMapping(
    @SerialName("recording_mbid") val recordingMbid: String = "",
    @SerialName("artist_name") val artistName: String = "",
    @SerialName("release_name") val releaseName: String = "",
    @SerialName("track_name") val trackName: String = "",
    @SerialName("spotify_track_ids") val spotifyTrackIds: List<String> = emptyList(),
)
