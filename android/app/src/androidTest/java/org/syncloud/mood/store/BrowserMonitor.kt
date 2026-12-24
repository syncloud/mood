package org.syncloud.mood.store

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import java.util.concurrent.BlockingQueue

class BrowserMonitor(private val opened: BlockingQueue<String>) : Instrumentation.ActivityMonitor() {

    override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
        if (intent.action != Intent.ACTION_VIEW || intent.data?.scheme !in WEB) return null
        opened.put(intent.dataString.orEmpty())
        return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
    }

    private companion object {
        val WEB = setOf("http", "https")
    }
}
