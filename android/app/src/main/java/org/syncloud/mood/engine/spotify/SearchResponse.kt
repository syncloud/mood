package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class SearchResponse(
    val tracks: TrackPage = TrackPage(),
)
