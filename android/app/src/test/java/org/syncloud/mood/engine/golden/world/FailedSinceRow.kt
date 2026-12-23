package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class FailedSinceRow(val key: String = "", val since: String = "", val failed: Boolean = false)
