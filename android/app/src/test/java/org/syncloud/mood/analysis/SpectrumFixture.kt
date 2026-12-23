package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class SpectrumFixture(val samples: Int, val rate: Int, val seed: Long, val magnitude: List<Float>)
