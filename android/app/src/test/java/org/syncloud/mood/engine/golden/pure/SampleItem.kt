package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SampleItem(
    val key: String = "",
    val weight: Double = 0.0,
)
