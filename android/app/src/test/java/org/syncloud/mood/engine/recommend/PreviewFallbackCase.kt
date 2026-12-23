package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.deezer.Track

class PreviewFallbackCase(
    val name: String,
    val tracks: List<Track>,
    val analysed: String = "",
    val stored: List<String> = emptyList(),
    val missing: List<String> = emptyList(),
    val failure: Boolean = false,
)
