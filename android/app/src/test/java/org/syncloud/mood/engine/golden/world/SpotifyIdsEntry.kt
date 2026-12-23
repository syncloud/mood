package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class SpotifyIdsEntry(val mbid: String = "", val ids: List<String> = emptyList())
