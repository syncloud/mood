package org.syncloud.mood.engine

data class CubePlay(
    val playlistUri: String,
    val started: Boolean,
    val exact: Int,
    val relaxed: Int,
    val uris: List<String>,
)
