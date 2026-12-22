package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SelectRequest(
    val axes: List<AxisRow> = emptyList(),
    val blocked: List<String> = emptyList(),
    val limit: Int = 0,
    val perArtist: Int = 0,
    val picks: List<PickRow> = emptyList(),
    val exact: Int = 0,
    val relaxed: Int = 0,
)
