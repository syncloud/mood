package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class AxisRow(
    val key: String = "",
    val value: Double = 0.0,
)
