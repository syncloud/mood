package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.textkey.TextKey

class Candidate(
    val artist: String,
    val title: String,
    var recordingMbid: String = "",
    var votes: Double = 0.0,
    val via: String = "",
    val seeds: MutableList<String> = mutableListOf(),
    var deezer: Track = Track(),
    var hasDeezer: Boolean = false,
    var excluded: Boolean = false,
    var vector: FloatArray? = null,
    var audio: Double = 0.0,
    var audioLabel: String = "",
    var popularity: Double = 0.0,
    var score: Double = 0.0,
    var spotifyTried: Boolean = false,
) {

    fun key(): String = TextKey.track(artist, title)

    fun isrc(): String = if (hasDeezer) deezer.isrc else ""

    fun durationMs(): Int = if (hasDeezer) deezer.duration * 1000 else 0

    fun vectorKey(): String = if (!hasDeezer || deezer.id == 0L) "" else VectorKeys.deezer(deezer.id)
}
