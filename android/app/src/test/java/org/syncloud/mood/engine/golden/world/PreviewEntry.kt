package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class PreviewEntry(val url: String = "", val vector: List<Float> = emptyList())
