package org.syncloud.mood.store

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class StoreWalkTest {

    @get:Rule
    val session = StoreSession()

    private val app = session.app
    private val device = session.device
    private val recorder = session.recorder
    private val screen = session.screen

    @Test
    fun aNewUserFindsMusicForTheirMood() {
        screen.launch()
        setUpLikeANewUser()
        watchTheFirstRun()
        pickOnTheCube()
        drawOnTheCircle()
        openSettings()
        recordTheDemo()
        assertEquals(emptyList<String>(), app.services.problems)
    }

    private fun setUpLikeANewUser() {
        session.wizard.walk { step ->
            when (step) {
                "welcome" -> shot("01-welcome")
                "choose_view" -> shot("02-choose-view")
            }
        }
    }

    private fun shot(name: String) {
        SystemClock.sleep(SETTLE_MILLIS)
        recorder.screenshot(name)
    }

    private fun watchTheFirstRun() {
        screen.until(RUN_MILLIS, "the first analysis") {
            app.media.previewsServed >= ANALYSING_SHOT && screen.shows("first-run-panel") && screen.shows("stage-progress-count")
        }
        recorder.screenshot("03-first-run")
        screen.until(RUN_MILLIS, "the first recommendations") { app.account.written(DISCOVER_PLAYLIST) > 0 }
        screen.untilSettled(RUN_MILLIS, "the analysis to finish") { screen.shows("progress-badge") || screen.shows("first-run-panel") }
    }

    private fun pickOnTheCube() {
        screen.tapCube(0.76f, 0.26f)
        SystemClock.sleep(SHOT_DELAY_MILLIS)
        recorder.screenshot("04-cube-pick")
        turnCube(horizontal = true, settleMillis = PAUSE_MILLIS)
        screen.tapCube(0.3f, 0.7f)
        SystemClock.sleep(SHOT_DELAY_MILLIS)
        recorder.screenshot("05-cube-turned")
    }

    private fun drawOnTheCircle() {
        screen.tagged("view-switch").click()
        waitForCircle()
        val before = app.player.plays
        draw(listOf("energy-high", "mood-high", "novelty-high")) {
            recorder.screenshot("06-circle-countdown")
        }
        screen.waitForSong(before)
        SystemClock.sleep(SHOT_DELAY_MILLIS)
        recorder.screenshot("07-circle-playing")
    }

    private fun openSettings() {
        screen.tagged("open-settings").click()
        screen.tagged("settings-screen")
        scrollToTheEnd(screen.tagged("settings-scroll"))
        screen.tagged("settings-credits")
        SystemClock.sleep(SETTLE_MILLIS)
        recorder.screenshot("08-settings")
        screen.tagged("settings-credits").click()
        assertEquals(CREDITS_LINK, session.opened.poll(LINK_SECONDS, TimeUnit.SECONDS))
        screen.tagged("close-settings").click()
        screen.tagged("now-playing")
    }

    private fun recordTheDemo() {
        session.display.shrink()
        screen.until(CIRCLE_MILLIS, "the circle to lay out at the video size") {
            device.findObject(By.res(CIRCLE_WORD))?.visibleBounds?.let { it.width() < SHRUNK_MARKER_PX } == true
        }
        session.demo.statusBar()
        SystemClock.sleep(SETTLE_MILLIS)
        recorder.startVideo("store-demo", VIDEO_LIMIT_SECONDS)
        val started = SystemClock.uptimeMillis()
        SystemClock.sleep(LEAD_MILLIS)
        val before = app.player.plays
        draw(listOf("energy-low", "mood-low", "novelty-low")) {}
        screen.waitForSong(before)
        SystemClock.sleep(SONG_MILLIS)
        screen.tagged("now-playing-like").click()
        SystemClock.sleep(LIKE_MILLIS)
        screen.tagged("view-switch").click()
        screen.tagged("cube-face")
        SystemClock.sleep(LEAD_MILLIS)
        screen.tapCube(0.72f, 0.28f)
        SystemClock.sleep(SONG_MILLIS)
        turnCube(horizontal = true, settleMillis = TURN_SETTLE_MILLIS)
        val millis = SystemClock.uptimeMillis() - started
        recorder.stopVideo()
        session.display.restore()
        assertTrue("the demo took $millis ms, more than the $VIDEO_LIMIT_SECONDS s the video may last", millis < MAX_VIDEO_MILLIS)
    }

    private fun scrollToTheEnd(area: UiObject2) {
        var swipes = 0
        while (area.scroll(Direction.DOWN, 1f)) {
            swipes++
            if (swipes > MAX_SWIPES) throw AssertionError("${area.resourceName} never reached its end")
        }
    }

    private fun waitForCircle() {
        screen.until(CIRCLE_MILLIS, "the circle to lay out its words") { device.hasObject(By.res(CIRCLE_WORD)) }
    }

    private fun turnCube(horizontal: Boolean, settleMillis: Long) {
        val face = screen.tagged("cube-face").visibleBounds
        val reach = face.width() * TURN_REACH
        val finger = session.finger
        finger.down(face.exactCenterX(), face.exactCenterY())
        if (horizontal) finger.moveTo(face.exactCenterX() - reach, face.exactCenterY(), TURN_MILLIS)
        else finger.moveTo(face.exactCenterX(), face.exactCenterY() + reach, TURN_MILLIS)
        finger.up()
        SystemClock.sleep(settleMillis)
    }

    private fun draw(words: List<String>, whileHolding: () -> Unit) {
        val points = words.map { screen.tagged("circle-node-$it").visibleBounds }
        val centre = screen.tagged("circle-centre").visibleBounds
        val finger = session.finger
        finger.down(points.first().exactCenterX(), points.first().exactCenterY())
        points.drop(1).forEach { finger.moveTo(it.exactCenterX(), it.exactCenterY(), STROKE_MILLIS) }
        finger.moveTo(centre.exactCenterX(), centre.exactCenterY(), STROKE_MILLIS)
        finger.hold(HALF_HOLD_MILLIS)
        whileHolding()
        finger.hold(HOLD_MILLIS - HALF_HOLD_MILLIS)
        finger.up()
    }

    private companion object {
        const val DISCOVER_PLAYLIST = "Syncloud Mood"
        const val ANALYSING_SHOT = 10
        const val CIRCLE_MILLIS = 120_000L
        const val RUN_MILLIS = 40L * 60 * 1000
        const val LINK_SECONDS = 30L
        const val CREDITS_LINK = "https://essentia.upf.edu/models.html"
        const val MAX_SWIPES = 10
        const val SETTLE_MILLIS = 1_500L
        const val SHOT_DELAY_MILLIS = 1_800L
        const val PAUSE_MILLIS = 1_200L
        const val LEAD_MILLIS = 1_000L
        const val SONG_MILLIS = 1_500L
        const val LIKE_MILLIS = 1_300L
        const val TURN_SETTLE_MILLIS = 1_500L
        const val STROKE_MILLIS = 300L
        const val HALF_HOLD_MILLIS = 900L
        const val HOLD_MILLIS = 2_300L
        const val TURN_MILLIS = 280L
        const val TURN_REACH = 0.38f
        const val VIDEO_LIMIT_SECONDS = 60
        const val CIRCLE_WORD = "circle-node-electronic-low"
        const val SHRUNK_MARKER_PX = 50
        const val MAX_VIDEO_MILLIS = VIDEO_LIMIT_SECONDS * 1_000L - 1_000L
    }
}
