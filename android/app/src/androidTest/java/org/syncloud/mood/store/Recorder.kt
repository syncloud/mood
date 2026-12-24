package org.syncloud.mood.store

import java.io.InputStream

class Recorder(private val shell: DeviceShell, private val directory: String) {

    private var video: InputStream? = null

    fun prepare() {
        shell.run("rm -rf $directory")
        shell.run("mkdir -p $directory")
    }

    fun screenshot(name: String) {
        shell.run("screencap -p $directory/$name.png")
    }

    fun startVideo(name: String, limitSeconds: Int) {
        shell.run("settings put system show_touches 1")
        val running = shell.start("screenrecord --verbose --size $SIZE --bit-rate $BIT_RATE --time-limit $limitSeconds $directory/$name.mp4")
        video = running
        awaitRecording(running)
    }

    fun stopVideo() {
        val running = video ?: return
        video = null
        shell.run("pkill -INT screenrecord")
        shell.finish(running)
        shell.run("settings put system show_touches 0")
    }

    private fun awaitRecording(running: InputStream) {
        val line = StringBuilder()
        while (true) {
            val next = running.read()
            if (next < 0) throw AssertionError("screenrecord stopped before it recorded: $line")
            if (next != '\n'.code) {
                line.append(next.toChar())
            } else if (line.startsWith(RECORDING)) {
                return
            } else {
                line.clear()
            }
        }
    }

    private companion object {
        const val SIZE = "720x1280"
        const val BIT_RATE = 6_000_000
        const val RECORDING = "Content area is"
    }
}
