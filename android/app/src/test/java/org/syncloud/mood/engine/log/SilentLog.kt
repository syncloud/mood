package org.syncloud.mood.engine.log

object SilentLog : EngineLog {
    override fun debug(message: String, vararg fields: Any?) = Unit
    override fun info(message: String, vararg fields: Any?) = Unit
    override fun warn(message: String, vararg fields: Any?) = Unit
    override fun error(message: String, vararg fields: Any?) = Unit
}
