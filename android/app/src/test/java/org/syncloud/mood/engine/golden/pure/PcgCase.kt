package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class PcgCase(
    val seed1: String = "0",
    val seed2: String = "0",
    val uint64: List<String> = emptyList(),
    val float64: List<Double> = emptyList(),
    val intN: List<IntNCase> = emptyList(),
)
