package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.Serializable

@Serializable
data class ArtistSearchResponse(
    val artists: List<Artist> = emptyList(),
)
