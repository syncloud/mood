package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class MergeArtistsCase(
    val top: List<ArtistRefRow> = emptyList(),
    val seeds: List<SeedRow> = emptyList(),
    val merged: List<ArtistRefRow> = emptyList(),
)
