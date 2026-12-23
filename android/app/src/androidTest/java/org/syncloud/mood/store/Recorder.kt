package org.syncloud.mood.store

import android.os.ParcelFileDescriptor

class Recorder(private val shell: DeviceShell, private val directory: String) {

    private var video: ParcelFileDescriptor? = null

    fun prepare() {
        shell.run("rm -rf $directory")
        shell.run("mkdir -p $directory")
    }

    fun screenshot(name: String) {
        shell.run("screencap -p $directory/$name.png")
    }

    fun startVideo(name: String, limitSeconds: Int) {
        shell.run("settings put system show_touches 1")
        video = shell.start("screenrecord --size $SIZE --bit-rate $BIT_RATE --time-limit $limitSeconds $directory/$name.mp4")
    }

    fun stopVideo() {
        val running = video ?: return
        video = null
        shell.run("pkill -INT screenrecord")
        shell.finish(running)
        shell.run("settings put system show_touches 0")
    }

    private companion object {
        const val SIZE = "720x1280"
        const val BIT_RATE = 6_000_000
    }
}
