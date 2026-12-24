package org.syncloud.mood.store

import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import java.util.regex.Pattern

class Wizard(private val screen: StoreScreen, private val device: UiDevice, private val browser: FakeBrowser) {

    fun walk(stopAt: String = "", beforeNext: (String) -> Unit = {}) {
        while (true) {
            val step = currentStep()
            if (step == stopAt) return
            act(step)
            beforeNext(step)
            next()
            if (step == DONE) {
                screen.tagged("open-settings")
                return
            }
            screen.until(STEP_MILLIS, "the wizard to leave $step") { currentStep() != step }
        }
    }

    fun currentStep(): String =
        device.wait(Until.findObject(By.res(STEP)), STEP_MILLIS)?.resourceName?.removePrefix("setup-step-")
            ?: throw AssertionError("no setup step is showing")

    private fun act(step: String) {
        when (step) {
            "client_id" -> screen.tagged("setup-client-id").text = CLIENT_ID
            "login" -> {
                screen.tagged("setup-login").click()
                val link = browser.followNextLink(LINK_SECONDS)
                assertTrue(link, link.startsWith("http://127.0.0.1:"))
            }
            "spotify_app" -> if (!device.wait(Until.gone(By.res(CONNECT)), CONNECTED_MILLIS)) {
                device.wait(Until.findObject(By.res(CONNECT).enabled(true)), CONNECTED_MILLIS)?.click()
                if (!device.wait(Until.gone(By.res(CONNECT)), STEP_MILLIS)) {
                    throw AssertionError("the Spotify app never connected")
                }
            }
            "choose_view" -> screen.tagged("view-choice-cube").click()
        }
    }

    private fun next() {
        val button = device.wait(Until.findObject(By.res("setup-next").enabled(true)), STEP_MILLIS)
            ?: throw AssertionError("the wizard never enabled Next on ${currentStep()}")
        button.click()
    }

    private companion object {
        const val DONE = "done"
        const val CONNECT = "setup-connect"
        const val CLIENT_ID = "5f3c9a1d7e2b4c6a8d0f1e3b5a7c9d2e"
        const val STEP_MILLIS = 30_000L
        const val LINK_SECONDS = 30L
        const val CONNECTED_MILLIS = 3_000L
        val STEP: Pattern = Pattern.compile("setup-step-.*")
    }
}
