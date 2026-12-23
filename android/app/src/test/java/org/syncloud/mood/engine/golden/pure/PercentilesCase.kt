package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class PercentilesCase(
    val values: List<Double> = emptyList(),
    val ranks: List<Double> = emptyList(),
)
