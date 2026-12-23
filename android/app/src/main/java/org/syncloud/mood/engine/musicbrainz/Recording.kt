package org.syncloud.mood.engine.musicbrainz

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Recording(
    val id: String = "",
    val title: String = "",
    val length: Int = 0,
    @SerialName("first-release-date") val firstReleaseDate: String = "",
    @SerialName("artist-credit") val artistCredit: List<ArtistCredit> = emptyList(),
) {

    fun firstArtist(): Artist = if (artistCredit.isEmpty()) Artist() else artistCredit[0].artist
}
