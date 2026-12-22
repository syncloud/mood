package org.syncloud.mood.engine.listenbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SimilarArtist(
    val name: String = "",
    val score: Double = 0.0,
    @SerialName("reference_mbid") val referenceMbid: String = "",
)
