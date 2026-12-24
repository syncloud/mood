package org.syncloud.mood.store

import android.content.ComponentName

class ForegroundServices(private val shell: DeviceShell) {

    fun type(service: ComponentName): Int? {
        val name = service.flattenToShortString()
        val record = shell.run("dumpsys activity services ${service.packageName}")
            .split(RECORD)
            .firstOrNull { it.substringBefore('}').split(' ').contains(name) }
            ?: return null
        if (!record.contains(FOREGROUND)) return null
        return TYPES.find(record)?.groupValues?.get(1)?.toInt(16)
    }

    private companion object {
        const val RECORD = "* ServiceRecord{"
        const val FOREGROUND = "isForeground=true"
        val TYPES = Regex("types=(?:0x)?([0-9A-Fa-f]+)")
    }
}
