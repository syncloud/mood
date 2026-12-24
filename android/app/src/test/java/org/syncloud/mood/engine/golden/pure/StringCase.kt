package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class StringCase(
    val input: String = "",
    val output: String = "",
)
