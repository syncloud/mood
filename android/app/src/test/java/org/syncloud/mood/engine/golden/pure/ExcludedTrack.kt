package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ExcludedTrack(
    val uri: String = "",
    val isrc: String = "",
    val artist: String = "",
    val title: String = "",
)
