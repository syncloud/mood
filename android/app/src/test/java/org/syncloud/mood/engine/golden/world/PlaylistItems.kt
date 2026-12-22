package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistItems(val id: String = "", val uris: List<String> = emptyList())
