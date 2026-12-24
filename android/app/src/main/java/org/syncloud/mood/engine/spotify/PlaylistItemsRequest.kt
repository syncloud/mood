package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistItemsRequest(
    val uris: List<String> = emptyList(),
)
