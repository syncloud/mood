package org.syncloud.mood.store

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import okhttp3.OkHttpClient
import org.junit.rules.ExternalResource
import java.util.concurrent.LinkedBlockingQueue

class StoreSession : ExternalResource() {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation = instrumentation.getUiAutomation(Configurator.getInstance().uiAutomationFlags)
    val context: Context = instrumentation.targetContext
    val app = context.applicationContext as StoreApplication
    val device: UiDevice = UiDevice.getInstance(instrumentation)
    val shell = DeviceShell(automation)
    val recorder = Recorder(shell, OUTPUT)
    val demo = DemoMode(shell)
    val display = VideoDisplay(shell)
    val finger = Finger(automation)
    val opened = LinkedBlockingQueue<String>()
    private val monitor = BrowserMonitor(opened)
    private val browser = FakeBrowser(opened, OkHttpClient.Builder().followRedirects(false).build(), context)
    val screen = StoreScreen(context, device, finger, app)
    val wizard = Wizard(screen, device, browser)

    override fun before() {
        Configurator.getInstance().waitForIdleTimeout = IDLE_MILLIS
        instrumentation.addMonitor(monitor)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            automation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        recorder.prepare()
        demo.enter()
    }

    override fun after() {
        recorder.stopVideo()
        display.restore()
        demo.exit()
        instrumentation.removeMonitor(monitor)
    }

    companion object {
        const val OUTPUT = "/data/local/tmp/store-media"
        private const val IDLE_MILLIS = 300L
    }
}
