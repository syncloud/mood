package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class Rfc3339Case(
    val unixNanos: String = "0",
    val text: String = "",
)
