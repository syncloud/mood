package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class MelFixture(val samples: Int, val rate: Int, val seed: Long, val frames: Int, val bands: Int, val values: List<Float>)
