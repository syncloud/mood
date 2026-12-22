package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.spotify.Device

@Serializable
data class ChooseDeviceCase(
    val devices: List<Device> = emptyList(),
    val found: Boolean = false,
    val id: String = "",
)
