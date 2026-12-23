package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class ExternalIds(
    val isrc: String = "",
)
