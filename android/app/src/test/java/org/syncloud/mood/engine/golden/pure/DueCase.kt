package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class DueCase(
    val now: String = "",
    val songs: List<SongRefRow> = emptyList(),
    val known: List<SongMetaRow> = emptyList(),
    val limit: Int = 0,
    val uris: List<String> = emptyList(),
)
