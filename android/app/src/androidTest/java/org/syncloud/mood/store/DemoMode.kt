package org.syncloud.mood.store

import android.os.SystemClock

class DemoMode(private val shell: DeviceShell) {

    fun enter() {
        shell.run("cmd uimode night yes")
        shell.run("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural")
        shell.run("settings put global sysui_demo_allowed 1")
        SystemClock.sleep(RESTYLE_MILLIS)
        statusBar()
    }

    fun statusBar() {
        command("exit")
        SystemClock.sleep(SETTLE_MILLIS)
        command("enter")
        SystemClock.sleep(SETTLE_MILLIS)
        command("clock -e hhmm 0941")
        command("battery -e level 100 -e plugged false -e powersave false")
        command("network -e wifi show -e level 4 -e fully true")
        command("network -e mobile hide")
        command("network -e airplane hide")
        command("notifications -e visible false")
        command("status -e volume hide -e bluetooth hide -e location hide -e alarm hide -e zen hide -e mute hide -e speakerphone hide")
    }

    fun snoozeOthers(packageName: String) {
        shell.run("cmd notification list").lines()
            .filter { it.split('|').getOrNull(1).let { owner -> owner != null && owner != packageName } }
            .forEach { shell.run("cmd notification snooze --for $SNOOZE_MILLIS $it") }
    }

    fun exit() {
        command("exit")
    }

    private fun command(arguments: String) {
        shell.run("am broadcast -a com.android.systemui.demo -e command $arguments")
    }

    private companion object {
        const val SETTLE_MILLIS = 1_500L
        const val RESTYLE_MILLIS = 3_000L
        const val SNOOZE_MILLIS = 600_000L
    }
}
