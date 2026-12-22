package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class CubeNormalizeCase(
    val currentYear: Int = 0,
    val raw: List<Map<String, Double>> = emptyList(),
    val out: List<Map<String, Double>> = emptyList(),
)
