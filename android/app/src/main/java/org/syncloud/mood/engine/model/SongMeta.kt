package org.syncloud.mood.engine.model

import java.time.Instant

data class SongMeta(
    val uri: String = "",
    val deezerId: Long = 0,
    val rank: Int = 0,
    val year: Int = 0,
    val checkedAt: Instant = Instant.EPOCH,
)
