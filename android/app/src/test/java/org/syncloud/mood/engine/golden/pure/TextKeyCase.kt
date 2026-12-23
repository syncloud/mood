package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class TextKeyCase(
    val input: String = "",
    val title: String = "",
    val artist: String = "",
)
