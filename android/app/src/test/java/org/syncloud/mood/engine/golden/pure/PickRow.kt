package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class PickRow(
    val uri: String = "",
    val distance: Double = 0.0,
    val score: Double = 0.0,
    val failed: Int = 0,
)
