package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class SongMetaRow(
    val uri: String = "",
    val deezerId: Long = 0,
    val rank: Int = 0,
    val year: Int = 0,
    val checkedAt: String = "",
)
