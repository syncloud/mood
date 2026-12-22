package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class Image(
    val url: String = "",
    val width: Int = 0,
    val height: Int = 0,
)
