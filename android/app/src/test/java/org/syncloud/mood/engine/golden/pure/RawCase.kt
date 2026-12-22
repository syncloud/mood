package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class RawCase(
    val features: FeaturesRow = FeaturesRow(),
    val values: Map<String, Double> = emptyMap(),
)
