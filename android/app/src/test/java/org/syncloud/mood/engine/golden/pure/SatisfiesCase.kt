package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SatisfiesCase(
    val point: PointRow = PointRow(),
    val axis: AxisRow = AxisRow(),
    val satisfies: Boolean = false,
    val coordinate: Double = 0.0,
    val coordinateOk: Boolean = false,
    val distance: Double = 0.0,
    val distanceOk: Boolean = false,
)
