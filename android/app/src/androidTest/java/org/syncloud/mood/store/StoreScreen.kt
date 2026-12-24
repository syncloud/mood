package org.syncloud.mood.store

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

class StoreScreen(
    private val context: Context,
    private val device: UiDevice,
    private val finger: Finger,
    private val app: StoreApplication,
) {

    fun launch() {
        context.startActivity(launcher().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }

    fun bringBack() {
        context.startActivity(launcher().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun tagged(tag: String): UiObject2 =
        device.wait(Until.findObject(By.res(tag)), FIND_MILLIS) ?: throw AssertionError("nothing is tagged $tag")

    fun shows(tag: String): Boolean = device.hasObject(By.res(tag))

    fun tapCube(across: Float, down: Float) {
        val face = tagged("cube-face").visibleBounds
        val before = app.player.plays
        finger.tap(face.left + face.width() * across, face.top + face.height() * down)
        waitForSong(before)
    }

    fun waitForSong(playsBefore: Int) {
        until(PLAY_MILLIS, "a new pick to play") { app.player.plays > playsBefore && app.player.playing != null }
        val song = app.player.playing ?: throw AssertionError("the player stopped")
        until(PLAY_MILLIS, "the strip to show ${song.title}") { device.findObject(By.res("now-playing-title"))?.text == song.title }
    }

    fun until(timeoutMillis: Long, what: String, done: () -> Boolean) {
        val started = SystemClock.uptimeMillis()
        while (!done()) {
            if (SystemClock.uptimeMillis() - started > timeoutMillis) throw AssertionError("timed out waiting for $what")
            SystemClock.sleep(POLL_MILLIS)
        }
        Log.i(TAG, "waited ${SystemClock.uptimeMillis() - started} ms for $what")
    }

    fun untilSettled(timeoutMillis: Long, what: String, busy: () -> Boolean) {
        var quietSince = 0L
        until(timeoutMillis, what) {
            if (busy()) {
                quietSince = 0L
                false
            } else {
                if (quietSince == 0L) quietSince = SystemClock.uptimeMillis()
                SystemClock.uptimeMillis() - quietSince > QUIET_MILLIS
            }
        }
    }

    private fun launcher(): Intent =
        context.packageManager.getLaunchIntentForPackage(context.packageName) ?: throw AssertionError("the app has no launcher activity")

    private companion object {
        const val TAG = "StoreWalk"
        const val FIND_MILLIS = 20_000L
        const val PLAY_MILLIS = 60_000L
        const val POLL_MILLIS = 250L
        const val QUIET_MILLIS = 5_000L
    }
}
