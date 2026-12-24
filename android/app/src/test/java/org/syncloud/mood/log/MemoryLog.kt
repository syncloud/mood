package org.syncloud.mood.log

import org.syncloud.mood.engine.log.EngineLog
import java.util.Collections

class MemoryLog : EngineLog {

    val lines: MutableList<String> = Collections.synchronizedList(mutableListOf())

    override fun debug(message: String, vararg fields: Any?) {
        lines += "debug $message"
    }

    override fun info(message: String, vararg fields: Any?) {
        lines += "info $message"
    }

    override fun warn(message: String, vararg fields: Any?) {
        lines += "warn $message"
    }

    override fun error(message: String, vararg fields: Any?) {
        lines += "error $message"
    }

    fun has(line: String): Boolean = synchronized(lines) { line in lines }
}
