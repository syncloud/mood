package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.deezer.Track

@Serializable
data class TopEntry(val id: Long = 0, val tracks: List<Track> = emptyList())
