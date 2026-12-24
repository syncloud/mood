package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class MbidRow(
    val key: String = "",
    val found: Boolean = true,
    val recordingMbid: String = "",
    val artistMbid: String = "",
    val artistName: String = "",
    val updatedAt: String = "",
)
