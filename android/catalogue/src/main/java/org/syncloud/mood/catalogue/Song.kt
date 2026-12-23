package org.syncloud.mood.catalogue

data class Song(
    val number: Int,
    val title: String,
    val artist: Artist,
    val album: Album,
    val style: Style,
    val tempo: Int,
    val root: Int,
    val minor: Boolean,
    val vocal: Boolean,
    val rank: Int,
    val seconds: Int,
    val savedDaysAgo: Int? = null,
) {
    val saved: Boolean
        get() = savedDaysAgo != null
}
