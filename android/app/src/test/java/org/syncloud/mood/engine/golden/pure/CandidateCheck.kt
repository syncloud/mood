package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class CandidateCheck(
    val artist: String = "",
    val title: String = "",
    val isrc: String = "",
    val allowed: Boolean = false,
)
