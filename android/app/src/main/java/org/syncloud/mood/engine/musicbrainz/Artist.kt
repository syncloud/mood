package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.Serializable

@Serializable
data class Artist(
    val id: String = "",
    val name: String = "",
    val score: Int = 0,
)
