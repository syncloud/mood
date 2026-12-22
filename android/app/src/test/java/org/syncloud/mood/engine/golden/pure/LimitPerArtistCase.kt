package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class LimitPerArtistCase(
    val artists: List<String> = emptyList(),
    val perArtist: Int = 0,
    val kept: List<Int> = emptyList(),
)
