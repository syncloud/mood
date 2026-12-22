package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class CreatePlaylistRequest(
    val name: String = "",
    val description: String = "",
    val public: Boolean = false,
)
