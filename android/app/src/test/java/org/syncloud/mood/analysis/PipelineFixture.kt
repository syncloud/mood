package org.syncloud.mood.analysis

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PipelineFixture(
    @SerialName("input_rate") val inputRate: Int,
    val samples: Int,
    val seed: Long,
    val resampled: Int,
    val patches: Int,
    val vector: List<Float>,
    val heads: List<PipelineHead>,
)
