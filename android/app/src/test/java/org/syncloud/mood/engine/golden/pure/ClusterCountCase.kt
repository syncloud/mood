package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ClusterCountCase(
    val n: Int = 0,
    val k: Int = 0,
)
