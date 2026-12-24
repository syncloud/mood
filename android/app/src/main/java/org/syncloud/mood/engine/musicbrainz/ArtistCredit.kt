package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ArtistCredit(
    val name: String = "",
    @SerialName("joinphrase") val joinPhrase: String = "",
    val artist: Artist = Artist(),
)
