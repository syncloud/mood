package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class PlayRequest(
    val uris: List<String> = emptyList(),
)
