package org.syncloud.mood.host

fun interface LogSink {
    fun write(priority: Int, tag: String, message: String, error: Throwable?)
}
