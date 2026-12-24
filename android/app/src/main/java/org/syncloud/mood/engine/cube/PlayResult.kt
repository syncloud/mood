package org.syncloud.mood.engine.cube

data class PlayResult(
    val picks: List<Pick>,
    val playlistUri: String,
    val started: Boolean,
    val exact: Int,
    val relaxed: Int,
)
