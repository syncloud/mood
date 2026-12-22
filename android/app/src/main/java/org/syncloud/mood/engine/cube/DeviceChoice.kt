package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.spotify.Device

object DeviceChoice {

    fun choose(devices: List<Device>): Device? {
        val usable = devices.filter { it.id.isNotEmpty() && !it.isRestricted }
        return usable.firstOrNull { it.isActive }
            ?: usable.firstOrNull { it.type.equals("smartphone", ignoreCase = true) }
            ?: usable.firstOrNull()
    }
}
