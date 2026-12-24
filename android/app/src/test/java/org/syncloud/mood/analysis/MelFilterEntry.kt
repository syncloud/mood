package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class MelFilterEntry(val band: Int, val bin: Int, val weight: Float)
