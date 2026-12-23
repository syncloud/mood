package org.syncloud.mood.engine.log

interface EngineLog {
    fun debug(message: String, vararg fields: Any?)
    fun info(message: String, vararg fields: Any?)
    fun warn(message: String, vararg fields: Any?)
    fun error(message: String, vararg fields: Any?)
}
