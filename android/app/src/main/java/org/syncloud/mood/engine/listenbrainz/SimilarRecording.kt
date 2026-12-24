package org.syncloud.mood.engine.listenbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SimilarRecording(
    @SerialName("recording_mbid") val recordingMbid: String = "",
    @SerialName("recording_name") val recordingName: String = "",
    @SerialName("artist_credit_name") val artistCreditName: String = "",
    @SerialName("release_name") val releaseName: String = "",
    val score: Double = 0.0,
    @SerialName("reference_mbid") val referenceMbid: String = "",
)
