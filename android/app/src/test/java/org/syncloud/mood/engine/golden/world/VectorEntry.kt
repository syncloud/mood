package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class VectorEntry(val key: String = "", val vector: List<Float> = emptyList(), val missing: Boolean = false)
