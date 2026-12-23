package org.syncloud.mood.store

import android.app.UiAutomation
import android.os.ParcelFileDescriptor

class DeviceShell(private val automation: UiAutomation) {

    fun run(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).use { it.readBytes().decodeToString() }

    fun start(command: String): ParcelFileDescriptor = automation.executeShellCommand(command)

    fun finish(running: ParcelFileDescriptor) {
        ParcelFileDescriptor.AutoCloseInputStream(running).use { it.readBytes() }
    }
}
