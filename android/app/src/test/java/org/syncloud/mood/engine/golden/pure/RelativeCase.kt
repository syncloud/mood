package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class RelativeCase(
    val score: Double = 0.0,
    val top: Double = 0.0,
    val value: Double = 0.0,
)
