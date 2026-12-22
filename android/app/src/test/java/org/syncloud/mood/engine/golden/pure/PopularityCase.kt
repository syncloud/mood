package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class PopularityCase(
    val hasDeezer: Boolean = false,
    val rank: Int = 0,
    val value: Double = 0.0,
)
