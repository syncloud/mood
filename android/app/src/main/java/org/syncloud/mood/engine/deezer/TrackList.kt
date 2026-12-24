package org.syncloud.mood.engine.deezer

import kotlinx.serialization.Serializable

@Serializable
data class TrackList(
    val data: List<Track> = emptyList(),
    val total: Int = 0,
)
