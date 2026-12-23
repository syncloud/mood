package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ArtistRefRow(
    val name: String = "",
    val mbid: String = "",
    val weight: Double = 0.0,
)
