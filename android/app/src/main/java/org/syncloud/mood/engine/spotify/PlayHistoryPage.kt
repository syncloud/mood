package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class PlayHistoryPage(
    val items: List<PlayHistory> = emptyList(),
)
