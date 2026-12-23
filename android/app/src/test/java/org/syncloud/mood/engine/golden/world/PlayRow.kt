package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class PlayRow(
    val axes: List<AxisRow> = emptyList(),
    val playlistUri: String = "",
    val started: Boolean = false,
    val exact: Int = 0,
    val relaxed: Int = 0,
    val picks: List<PickRow> = emptyList(),
    val error: String = "",
)
