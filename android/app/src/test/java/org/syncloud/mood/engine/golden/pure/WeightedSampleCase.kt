package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class WeightedSampleCase(
    val seed1: String = "0",
    val seed2: String = "0",
    val items: List<SampleItem> = emptyList(),
    val n: Int = 0,
    val rounds: List<List<String>> = emptyList(),
)
