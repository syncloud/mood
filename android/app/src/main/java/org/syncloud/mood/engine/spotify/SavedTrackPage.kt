package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class SavedTrackPage(
    val items: List<SavedTrack> = emptyList(),
    val next: String = "",
    val total: Int = 0,
)
