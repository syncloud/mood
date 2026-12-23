package org.syncloud.mood.engine.log

class RecordingLog : EngineLog {

    private val lock = Any()
    private val entries = mutableListOf<LogEntry>()

    override fun debug(message: String, vararg fields: Any?) = add(DEBUG, message, fields)

    override fun info(message: String, vararg fields: Any?) = add(INFO, message, fields)

    override fun warn(message: String, vararg fields: Any?) = add(WARN, message, fields)

    override fun error(message: String, vararg fields: Any?) = add(ERROR, message, fields)

    fun at(level: String): List<LogEntry> = synchronized(lock) { entries.filter { it.level == level } }

    private fun add(level: String, message: String, fields: Array<out Any?>) {
        val entry = LogEntry(level, message, LogLine.format(message, fields), LogLine.error(fields))
        synchronized(lock) { entries += entry }
    }

    companion object {
        const val DEBUG = "debug"
        const val INFO = "info"
        const val WARN = "warn"
        const val ERROR = "error"
    }
}
