package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class SelectCase(
    val points: List<PointRow> = emptyList(),
    val requests: List<SelectRequest> = emptyList(),
)
