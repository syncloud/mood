package org.syncloud.mood.store

import android.app.UiAutomation
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.InputStream

class DeviceShell(private val automation: UiAutomation) {

    fun run(command: String): String = start(command).use { it.readBytes().decodeToString() }

    fun start(command: String): InputStream = ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command))

    fun finish(running: InputStream) {
        running.use { it.readBytes() }
    }

    fun pull(path: String, into: File) {
        start("cat $path").use { input -> into.outputStream().use { input.copyTo(it) } }
    }

    fun push(from: File, path: String) {
        val (output, input) = automation.executeShellCommandRw("dd of=$path bs=$BLOCK_BYTES")
        ParcelFileDescriptor.AutoCloseOutputStream(input).use { sink -> from.inputStream().use { it.copyTo(sink) } }
        finish(ParcelFileDescriptor.AutoCloseInputStream(output))
    }

    private companion object {
        const val BLOCK_BYTES = 65_536
    }
}
