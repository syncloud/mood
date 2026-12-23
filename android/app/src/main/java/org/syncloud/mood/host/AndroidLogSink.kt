package org.syncloud.mood.host

import android.util.Log

class AndroidLogSink : LogSink {

    override fun write(priority: Int, tag: String, message: String, error: Throwable?) {
        when (priority) {
            Log.DEBUG -> Log.d(tag, message, error)
            Log.INFO -> Log.i(tag, message, error)
            Log.WARN -> Log.w(tag, message, error)
            else -> Log.e(tag, message, error)
        }
    }
}
