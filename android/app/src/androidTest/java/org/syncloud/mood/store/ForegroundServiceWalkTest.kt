package org.syncloud.mood.store

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.pm.ServiceInfo
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.syncloud.mood.player.BridgeNotifications
import org.syncloud.mood.player.BridgeService

@RunWith(AndroidJUnit4::class)
class ForegroundServiceWalkTest {

    @get:Rule
    val session = StoreSession()

    private val app = session.app
    private val device = session.device
    private val recorder = session.recorder
    private val screen = session.screen
    private val context = session.context
    private val notifications = AppNotifications(context.getSystemService(NotificationManager::class.java))
    private val services = ForegroundServices(session.shell)
    private val splicer = Splicer(session.shell, StoreSession.OUTPUT, context.cacheDir)

    @Test
    fun theUserSeesBothForegroundServicesFromOutsideTheApp() {
        screen.launch()
        session.wizard.walk(stopAt = "login")
        frameTheVideo()
        recorder.startVideo(SYNC_CLIP, CLIP_LIMIT_SECONDS)
        logInAndLeaveWhileItSyncs()
        recorder.stopVideo()
        waitForTheFirstRunToEnd()
        recorder.startVideo(PLAY_CLIP, CLIP_LIMIT_SECONDS)
        playAPickAndLeave()
        recorder.stopVideo()
        session.display.restore()
        val lengthUs = splicer.join(listOf(SYNC_CLIP, PLAY_CLIP), DEMO)
        assertTrue("$DEMO lasts $lengthUs us, more than $MAX_VIDEO_US", lengthUs < MAX_VIDEO_US)
        assertEquals(emptyList<String>(), app.services.problems)
    }

    private fun frameTheVideo() {
        session.display.shrink()
        screen.until(LAYOUT_MILLIS, "the wizard to lay out at the video size") {
            device.findObject(By.res(LOGIN_STEP))?.visibleBounds?.let { it.width() <= VIDEO_WIDTH_PX } == true
        }
        session.demo.statusBar()
        session.demo.snoozeOthers(context.packageName)
        SystemClock.sleep(SETTLE_MILLIS)
    }

    private fun logInAndLeaveWhileItSyncs() {
        SystemClock.sleep(LEAD_MILLIS)
        session.wizard.walk { SystemClock.sleep(STEP_MILLIS) }
        screen.until(SHOW_MILLIS, "the first run to show its progress") {
            screen.shows("first-run-panel") && screen.shows("stage-progress-count")
        }
        SystemClock.sleep(READ_MILLIS)
        readAboutTheRun()
        screen.until(PROMOTE_MILLIS, "the refresh to run as a foreground service") { notifications.foreground(REFRESH_CHANNEL) != null }
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, services.type(ComponentName(context, WORK_SERVICE)))
        lookAtTheShade(REFRESH_CHANNEL) { shown ->
            assertTrue("the refresh notification shows no progress", shown.notification.extras.containsKey(Notification.EXTRA_PROGRESS_MAX))
        }
        returnToTheApp()
    }

    private fun readAboutTheRun() {
        screen.tagged("first-run-more").click()
        SystemClock.sleep(BEAT_MILLIS)
        val panel = screen.tagged("first-run-panel").visibleBounds
        val finger = session.finger
        finger.down(panel.exactCenterX(), panel.top + panel.height() * DRAG_FROM)
        finger.moveTo(panel.exactCenterX(), panel.top + panel.height() * DRAG_TO, DRAG_MILLIS)
        finger.hold(BEAT_MILLIS)
        finger.up()
        SystemClock.sleep(READ_MILLIS)
        screen.tagged("progress-badge").click()
        screen.tagged("progress-sheet")
        SystemClock.sleep(SHEET_MILLIS)
        screen.tagged("progress-sheet-close").click()
        screen.until(SHOW_MILLIS, "the progress sheet to close") { !screen.shows("progress-sheet") }
    }

    private fun waitForTheFirstRunToEnd() {
        screen.until(RUN_MILLIS, "the first recommendations") { app.account.written(DISCOVER_PLAYLIST) > 0 }
        screen.untilSettled(RUN_MILLIS, "the refresh to leave the foreground") {
            notifications.foreground(REFRESH_CHANNEL) != null || screen.shows("progress-badge") || screen.shows("first-run-panel")
        }
    }

    private fun playAPickAndLeave() {
        screen.tagged("cube-face")
        SystemClock.sleep(LEAD_MILLIS)
        screen.tapCube(0.76f, 0.26f)
        val song = app.player.playing ?: throw AssertionError("the pick stopped playing")
        SystemClock.sleep(SONG_MILLIS)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK, services.type(ComponentName(context, BridgeService::class.java)))
        lookAtTheShade(BridgeNotifications.CHANNEL_ID) { shown ->
            assertEquals(BridgeNotifications.NOTIFICATION_ID, shown.id)
            assertEquals(song.title, shown.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
        }
        returnToTheApp()
    }

    private fun returnToTheApp() {
        screen.bringBack()
        screen.tagged("open-settings")
        SystemClock.sleep(BACK_MILLIS)
    }

    private fun lookAtTheShade(channel: String, verify: (StatusBarNotification) -> Unit) {
        SystemClock.sleep(BEAT_MILLIS)
        assertTrue("Home was not pressed", device.pressHome())
        SystemClock.sleep(HOME_MILLIS)
        assertTrue("the notification shade did not open", device.openNotification())
        SystemClock.sleep(SHADE_OPEN_MILLIS)
        verify(notifications.foreground(channel) ?: throw AssertionError("no foreground notification on $channel with the shade open"))
        SystemClock.sleep(SHADE_READ_MILLIS)
        verify(notifications.foreground(channel) ?: throw AssertionError("the $channel notification went away with the shade open"))
        assertTrue("the notification shade did not close", device.pressBack())
        SystemClock.sleep(SHADE_CLOSE_MILLIS)
    }

    private companion object {
        const val SYNC_CLIP = "fgs-sync"
        const val PLAY_CLIP = "fgs-play"
        const val DEMO = "fgs-demo"
        const val LOGIN_STEP = "setup-step-login"
        const val REFRESH_CHANNEL = "refresh"
        const val WORK_SERVICE = "androidx.work.impl.foreground.SystemForegroundService"
        const val DISCOVER_PLAYLIST = "Syncloud Mood"
        const val VIDEO_WIDTH_PX = 720
        const val CLIP_LIMIT_SECONDS = 60
        const val MAX_VIDEO_US = 44_000_000L
        const val LAYOUT_MILLIS = 30_000L
        const val SHOW_MILLIS = 30_000L
        const val PROMOTE_MILLIS = 60_000L
        const val RUN_MILLIS = 40L * 60 * 1000
        const val SETTLE_MILLIS = 1_500L
        const val LEAD_MILLIS = 800L
        const val STEP_MILLIS = 1_100L
        const val READ_MILLIS = 1_200L
        const val SHEET_MILLIS = 2_200L
        const val DRAG_MILLIS = 700L
        const val DRAG_FROM = 0.8f
        const val DRAG_TO = 0.35f
        const val BEAT_MILLIS = 600L
        const val HOME_MILLIS = 700L
        const val SHADE_OPEN_MILLIS = 700L
        const val SHADE_READ_MILLIS = 2_000L
        const val SHADE_CLOSE_MILLIS = 600L
        const val BACK_MILLIS = 1_200L
        const val SONG_MILLIS = 1_000L
    }
}
