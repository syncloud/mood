package org.syncloud.mood.host

import android.util.Log
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.log.LogLine

class LogcatLog(private val sink: LogSink) : EngineLog {

    override fun debug(message: String, vararg fields: Any?) {
        write(Log.DEBUG, message, fields)
    }

    override fun info(message: String, vararg fields: Any?) {
        write(Log.INFO, message, fields)
    }

    override fun warn(message: String, vararg fields: Any?) {
        write(Log.WARN, message, fields)
    }

    override fun error(message: String, vararg fields: Any?) {
        write(Log.ERROR, message, fields)
    }

    private fun write(priority: Int, message: String, fields: Array<out Any?>) {
        sink.write(priority, TAG, LogLine.format(message, fields), LogLine.error(fields))
    }

    private companion object {
        const val TAG = "MoodEngine"
    }
}
