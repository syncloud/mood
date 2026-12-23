package org.syncloud.mood.analysis

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ResampleCase(
    @SerialName("input_rate") val inputRate: Int,
    @SerialName("output_rate") val outputRate: Int,
    val samples: Int,
    val seed: Long,
    val output: List<Float>,
)
