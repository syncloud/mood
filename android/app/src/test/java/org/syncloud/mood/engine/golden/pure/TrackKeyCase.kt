package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class TrackKeyCase(
    val artist: String = "",
    val title: String = "",
    val key: String = "",
)
