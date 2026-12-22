package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class KeysCase(
    val artist: String = "",
    val title: String = "",
    val artistKey: String = "",
    val trackKey: String = "",
)
