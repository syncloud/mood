package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SignalsCase(
    val seeds: List<SeedRow> = emptyList(),
    val events: List<EventRow> = emptyList(),
    val positives: List<SeedRow> = emptyList(),
    val negatives: List<SeedRow> = emptyList(),
)
