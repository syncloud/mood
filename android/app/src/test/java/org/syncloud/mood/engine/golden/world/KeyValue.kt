package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class KeyValue(val key: String = "", val value: String = "")
