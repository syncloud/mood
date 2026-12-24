package org.syncloud.mood.engine.deezer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: Long = 0,
    val readable: Boolean = false,
    val title: String = "",
    @SerialName("title_short") val titleShort: String = "",
    val isrc: String = "",
    val duration: Int = 0,
    val rank: Int = 0,
    val preview: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    val artist: Artist = Artist(),
    val album: Album = Album(),
) {

    fun released(): String = releaseDate.ifEmpty { album.releaseDate }
}
