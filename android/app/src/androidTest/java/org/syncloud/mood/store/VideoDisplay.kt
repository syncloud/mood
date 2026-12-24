package org.syncloud.mood.store

class VideoDisplay(private val shell: DeviceShell) {

    fun shrink() {
        shell.run("wm size $SIZE")
        shell.run("wm density $DENSITY")
    }

    fun restore() {
        shell.run("wm size reset")
        shell.run("wm density reset")
    }

    private companion object {
        const val SIZE = "720x1280"
        const val DENSITY = 280
    }
}
