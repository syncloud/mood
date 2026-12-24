package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class Playlist(
    val id: String = "",
    val uri: String = "",
    val name: String = "",
)
