package org.syncloud.mood.engine.spotify

import kotlinx.serialization.Serializable

@Serializable
data class DeviceList(
    val devices: List<Device> = emptyList(),
)
