package org.syncloud.mood.engine.model

import java.time.Instant

data class MbidEntry(
    val recordingMbid: String = "",
    val artistMbid: String = "",
    val artistName: String = "",
    val updatedAt: Instant = Instant.EPOCH,
)
