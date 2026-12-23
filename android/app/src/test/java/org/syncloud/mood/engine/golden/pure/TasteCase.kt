package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class TasteCase(
    val seed1: String = "0",
    val seed2: String = "0",
    val positives: List<List<Float>> = emptyList(),
    val negatives: List<List<Float>> = emptyList(),
    val tastePositives: List<List<Float>> = emptyList(),
    val tasteNegatives: List<List<Float>> = emptyList(),
    val probes: List<TasteProbe> = emptyList(),
)
