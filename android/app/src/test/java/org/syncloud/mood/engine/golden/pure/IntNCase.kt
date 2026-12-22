package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class IntNCase(
    val n: Long = 0,
    val value: Long = 0,
)
