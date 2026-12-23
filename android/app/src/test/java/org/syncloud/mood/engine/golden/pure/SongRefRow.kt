package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SongRefRow(
    val uri: String = "",
    val name: String = "",
    val artist: String = "",
    val isrc: String = "",
)
