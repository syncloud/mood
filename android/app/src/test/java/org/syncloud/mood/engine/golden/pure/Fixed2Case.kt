package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class Fixed2Case(
    val value: Double = 0.0,
    val text: String = "",
)
