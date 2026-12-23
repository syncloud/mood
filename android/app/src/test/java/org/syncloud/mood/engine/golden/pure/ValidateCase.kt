package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ValidateCase(
    val axes: List<AxisRow> = emptyList(),
    val valid: Boolean = false,
)
