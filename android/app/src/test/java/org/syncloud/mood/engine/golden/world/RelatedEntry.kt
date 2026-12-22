package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.deezer.Artist

@Serializable
data class RelatedEntry(val id: Long = 0, val artists: List<Artist> = emptyList())
