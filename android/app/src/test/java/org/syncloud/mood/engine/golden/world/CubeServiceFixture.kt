package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class CubeServiceFixture(
    val now: String = "",
    val points: List<PointRow> = emptyList(),
    val featureCount: Int = 0,
    val plays: List<PlayRow> = emptyList(),
)
