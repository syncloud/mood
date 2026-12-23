package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class NoveltyProbe(
    val uri: String = "",
    val artist: String = "",
    val via: String = "",
    val value: Double = 0.0,
    val ok: Boolean = false,
)
