package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class RankedCandidate(
    val artist: String = "",
    val title: String = "",
    val mbid: String = "",
    val votes: Double = 0.0,
    val via: String = "",
    val seeds: List<String> = emptyList(),
    val hasDeezer: Boolean = false,
    val deezerId: Long = 0,
    val isrc: String = "",
    val key: String = "",
    val vectorKey: String = "",
)
