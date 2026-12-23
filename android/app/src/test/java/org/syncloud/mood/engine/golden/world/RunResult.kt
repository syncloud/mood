package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class RunResult(
    val advanceHours: Long = 0,
    val error: String = "",
    val playlists: List<PlaylistItems> = emptyList(),
    val created: List<String> = emptyList(),
    val recommendations: List<RecommendationRow> = emptyList(),
    val pool: List<PoolRow> = emptyList(),
    val library: List<LibraryRow> = emptyList(),
    val vectors: List<VectorEntry> = emptyList(),
    val failures: List<String> = emptyList(),
    val mbids: List<MbidRow> = emptyList(),
    val lastError: String = "",
    val settings: List<KeyValue> = emptyList(),
    val musicbrainzCalls: Int = 0,
    val embedCalls: Int = 0,
)
