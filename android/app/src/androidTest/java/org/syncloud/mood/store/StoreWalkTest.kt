package org.syncloud.mood.store

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class StoreWalkTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val app = context.applicationContext as StoreApplication
    private val device = UiDevice.getInstance(instrumentation)
    private val automation = instrumentation.getUiAutomation(Configurator.getInstance().uiAutomationFlags)
    private val shell = DeviceShell(automation)
    private val recorder = Recorder(shell, OUTPUT)
    private val demo = DemoMode(shell)
    private val display = VideoDisplay(shell)
    private val finger = Finger(automation)
    private val opened = LinkedBlockingQueue<String>()
    private val monitor = BrowserMonitor(opened)
    private val browser = FakeBrowser(opened, OkHttpClient.Builder().followRedirects(false).build(), context)

    @Before
    fun setUp() {
        Configurator.getInstance().waitForIdleTimeout = IDLE_MILLIS
        instrumentation.addMonitor(monitor)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            automation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        recorder.prepare()
        demo.enter()
    }

    @After
    fun tearDown() {
        recorder.stopVideo()
        display.restore()
        demo.exit()
        instrumentation.removeMonitor(monitor)
    }

    @Test
    fun aNewUserFindsMusicForTheirMood() {
        launch()
        setUpLikeANewUser()
        watchTheFirstRun()
        pickOnTheCube()
        drawOnTheCircle()
        openSettings()
        recordTheDemo()
        assertEquals(emptyList<String>(), app.services.problems)
    }

    private fun launch() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: throw AssertionError("the app has no launcher activity")
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }

    private fun setUpLikeANewUser() {
        var welcomed = false
        while (true) {
            val step = currentStep()
            when (step) {
                "welcome" -> if (!welcomed) {
                    SystemClock.sleep(SETTLE_MILLIS)
                    recorder.screenshot("01-welcome")
                    welcomed = true
                }
                "client_id" -> tagged("setup-client-id").text = CLIENT_ID
                "login" -> {
                    tagged("setup-login").click()
                    val link = browser.followNextLink(LINK_SECONDS)
                    assertTrue(link, link.startsWith("http://127.0.0.1:"))
                }
                "spotify_app" -> {
                    device.wait(Until.findObject(By.res("setup-connect").enabled(true)), CONNECTED_MILLIS)?.click()
                    if (!device.wait(Until.gone(By.res("setup-connect")), STEP_MILLIS)) {
                        throw AssertionError("the Spotify app never connected")
                    }
                }
                "done" -> {
                    next()
                    tagged("open-settings")
                    return
                }
                else -> device.findObject(By.res("view-choice-cube"))?.let { choice ->
                    choice.click()
                    SystemClock.sleep(SETTLE_MILLIS)
                    recorder.screenshot("02-choose-view")
                }
            }
            next()
            until(STEP_MILLIS, "the wizard to leave $step") { currentStep() != step }
        }
    }

    private fun watchTheFirstRun() {
        until(RUN_MILLIS, "the first analysis") {
            app.media.previewsServed >= ANALYSING_SHOT && device.hasObject(By.res("first-run-panel")) && device.hasObject(By.res("stage-progress-count"))
        }
        recorder.screenshot("03-first-run")
        until(RUN_MILLIS, "the first recommendations") { app.account.written(DISCOVER_PLAYLIST) > 0 }
        var quietSince = 0L
        until(RUN_MILLIS, "the analysis to finish") {
            if (device.hasObject(By.res("progress-badge")) || device.hasObject(By.res("first-run-panel"))) {
                quietSince = 0L
                false
            } else {
                if (quietSince == 0L) quietSince = SystemClock.uptimeMillis()
                SystemClock.uptimeMillis() - quietSince > QUIET_MILLIS
            }
        }
    }

    private fun pickOnTheCube() {
        tapCube(0.76f, 0.26f)
        SystemClock.sleep(SHOT_DELAY_MILLIS)
        recorder.screenshot("04-cube-pick")
        turnCube(horizontal = true)
        tapCube(0.3f, 0.7f)
        SystemClock.sleep(SHOT_DELAY_MILLIS)
        recorder.screenshot("05-cube-turned")
    }

    private fun drawOnTheCircle() {
        tagged("view-switch").click()
        waitForCircle()
        val before = app.player.plays
        draw(listOf("energy-high", "mood-high", "novelty-high")) {
            recorder.screenshot("06-circle-countdown")
        }
        waitForSong(before)
        SystemClock.sleep(SHOT_DELAY_MILLIS)
        recorder.screenshot("07-circle-playing")
    }

    private fun openSettings() {
        tagged("open-settings").click()
        tagged("settings-screen")
        scrollToTheEnd(tagged("settings-scroll"))
        tagged("settings-credits")
        SystemClock.sleep(SETTLE_MILLIS)
        recorder.screenshot("08-settings")
        tagged("settings-credits").click()
        assertEquals(CREDITS_LINK, opened.poll(LINK_SECONDS, TimeUnit.SECONDS))
        tagged("close-settings").click()
        tagged("now-playing")
    }

    private fun recordTheDemo() {
        display.shrink()
        until(CIRCLE_MILLIS, "the circle to lay out at the video size") {
            device.findObject(By.res(CIRCLE_WORD))?.visibleBounds?.let { it.width() < SHRUNK_MARKER_PX } == true
        }
        demo.statusBar()
        SystemClock.sleep(SETTLE_MILLIS)
        val started = SystemClock.uptimeMillis()
        recorder.startVideo("store-demo", VIDEO_LIMIT_SECONDS)
        SystemClock.sleep(PAUSE_MILLIS)
        val before = app.player.plays
        draw(listOf("energy-low", "mood-low", "novelty-low")) {}
        waitForSong(before)
        SystemClock.sleep(LINGER_MILLIS)
        tagged("now-playing-like").click()
        SystemClock.sleep(LINGER_MILLIS)
        tagged("view-switch").click()
        tagged("cube-face")
        SystemClock.sleep(PAUSE_MILLIS)
        tapCube(0.72f, 0.28f)
        SystemClock.sleep(LINGER_MILLIS)
        turnCube(horizontal = true)
        SystemClock.sleep((MIN_VIDEO_MILLIS - (SystemClock.uptimeMillis() - started)).coerceAtLeast(PAUSE_MILLIS))
        val millis = SystemClock.uptimeMillis() - started
        recorder.stopVideo()
        display.restore()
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
        until(CIRCLE_MILLIS, "the circle to lay out its words") { device.hasObject(By.res(CIRCLE_WORD)) }
    }

    private fun tapCube(across: Float, down: Float) {
        val face = tagged("cube-face").visibleBounds
        val before = app.player.plays
        finger.tap(face.left + face.width() * across, face.top + face.height() * down)
        waitForSong(before)
    }

    private fun turnCube(horizontal: Boolean) {
        val face = tagged("cube-face").visibleBounds
        val reach = face.width() * TURN_REACH
        finger.down(face.exactCenterX(), face.exactCenterY())
        if (horizontal) finger.moveTo(face.exactCenterX() - reach, face.exactCenterY(), TURN_MILLIS)
        else finger.moveTo(face.exactCenterX(), face.exactCenterY() + reach, TURN_MILLIS)
        finger.up()
        SystemClock.sleep(PAUSE_MILLIS)
    }

    private fun draw(words: List<String>, whileHolding: () -> Unit) {
        val points = words.map { tagged("circle-node-$it").visibleBounds }
        val centre = tagged("circle-centre").visibleBounds
        finger.down(points.first().exactCenterX(), points.first().exactCenterY())
        points.drop(1).forEach { finger.moveTo(it.exactCenterX(), it.exactCenterY(), STROKE_MILLIS) }
        finger.moveTo(centre.exactCenterX(), centre.exactCenterY(), STROKE_MILLIS)
        finger.hold(HALF_HOLD_MILLIS)
        whileHolding()
        finger.hold(HOLD_MILLIS - HALF_HOLD_MILLIS)
        finger.up()
    }

    private fun waitForSong(playsBefore: Int) {
        until(PLAY_MILLIS, "a new pick to play") { app.player.plays > playsBefore && app.player.playing != null }
        val song = app.player.playing ?: throw AssertionError("the player stopped")
        until(PLAY_MILLIS, "the strip to show ${song.title}") { device.findObject(By.res("now-playing-title"))?.text == song.title }
    }

    private fun next() {
        val button = device.wait(Until.findObject(By.res("setup-next").enabled(true)), STEP_MILLIS)
            ?: throw AssertionError("the wizard never enabled Next on ${currentStep()}")
        button.click()
    }

    private fun currentStep(): String =
        device.wait(Until.findObject(By.res(STEP)), STEP_MILLIS)?.resourceName?.removePrefix("setup-step-")
            ?: throw AssertionError("no setup step is showing")

    private fun tagged(tag: String): UiObject2 =
        device.wait(Until.findObject(By.res(tag)), FIND_MILLIS) ?: throw AssertionError("nothing is tagged $tag")

    private fun until(timeoutMillis: Long, what: String, done: () -> Boolean) {
        val started = SystemClock.uptimeMillis()
        while (!done()) {
            if (SystemClock.uptimeMillis() - started > timeoutMillis) throw AssertionError("timed out waiting for $what")
            SystemClock.sleep(POLL_MILLIS)
        }
        Log.i(TAG, "waited ${SystemClock.uptimeMillis() - started} ms for $what")
    }

    private companion object {
        const val TAG = "StoreWalk"
        const val OUTPUT = "/data/local/tmp/store-media"
        const val CLIENT_ID = "5f3c9a1d7e2b4c6a8d0f1e3b5a7c9d2e"
        const val DISCOVER_PLAYLIST = "Syncloud Mood"
        const val ANALYSING_SHOT = 10
        const val IDLE_MILLIS = 300L
        const val CIRCLE_MILLIS = 120_000L
        const val FIND_MILLIS = 20_000L
        const val STEP_MILLIS = 30_000L
        const val PLAY_MILLIS = 60_000L
        const val RUN_MILLIS = 40L * 60 * 1000
        const val QUIET_MILLIS = 5_000L
        const val POLL_MILLIS = 250L
        const val LINK_SECONDS = 30L
        const val CREDITS_LINK = "https://essentia.upf.edu/models.html"
        const val MAX_SWIPES = 10
        const val CONNECTED_MILLIS = 3_000L
        const val SETTLE_MILLIS = 1_500L
        const val SHOT_DELAY_MILLIS = 1_800L
        const val PAUSE_MILLIS = 1_200L
        const val LINGER_MILLIS = 2_500L
        const val STROKE_MILLIS = 450L
        const val HALF_HOLD_MILLIS = 900L
        const val HOLD_MILLIS = 2_600L
        const val TURN_MILLIS = 280L
        const val TURN_REACH = 0.38f
        const val VIDEO_LIMIT_SECONDS = 40
        const val CIRCLE_WORD = "circle-node-electronic-low"
        const val SHRUNK_MARKER_PX = 50
        const val MIN_VIDEO_MILLIS = 23_000L
        const val MAX_VIDEO_MILLIS = 39_000L
        val STEP: Pattern = Pattern.compile("setup-step-.*")
    }
}
