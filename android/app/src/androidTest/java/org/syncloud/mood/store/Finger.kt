package org.syncloud.mood.store

import android.app.UiAutomation
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent

class Finger(private val automation: UiAutomation) {

    private var downTime = 0L
    private var x = 0f
    private var y = 0f

    fun down(atX: Float, atY: Float) {
        downTime = SystemClock.uptimeMillis()
        x = atX
        y = atY
        inject(MotionEvent.ACTION_DOWN)
    }

    fun moveTo(toX: Float, toY: Float, millis: Long) {
        val fromX = x
        val fromY = y
        val steps = (millis / FRAME_MILLIS).coerceAtLeast(1)
        for (step in 1..steps) {
            val t = step.toFloat() / steps
            x = fromX + (toX - fromX) * t
            y = fromY + (toY - fromY) * t
            inject(MotionEvent.ACTION_MOVE)
            SystemClock.sleep(FRAME_MILLIS)
        }
    }

    fun hold(millis: Long) {
        SystemClock.sleep(millis)
    }

    fun up() {
        inject(MotionEvent.ACTION_UP)
    }

    fun tap(atX: Float, atY: Float) {
        down(atX, atY)
        SystemClock.sleep(TAP_MILLIS)
        up()
    }

    private fun inject(action: Int) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        automation.injectInputEvent(event, true)
        event.recycle()
    }

    private companion object {
        const val FRAME_MILLIS = 16L
        const val TAP_MILLIS = 60L
    }
}
