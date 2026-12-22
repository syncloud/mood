package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class CandidateSetCase(
    val adds: List<CandidateAdd> = emptyList(),
    val ranked: List<RankedCandidate> = emptyList(),
)
