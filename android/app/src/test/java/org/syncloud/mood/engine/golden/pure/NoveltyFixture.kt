package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class NoveltyFixture(
    val library: List<LibraryRow> = emptyList(),
    val events: List<EventRow> = emptyList(),
    val probes: List<NoveltyProbe> = emptyList(),
)
