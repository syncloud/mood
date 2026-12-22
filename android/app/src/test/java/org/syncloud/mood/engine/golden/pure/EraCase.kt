package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class EraCase(
    val year: Int = 0,
    val currentYear: Int = 0,
    val value: Double = 0.0,
)
