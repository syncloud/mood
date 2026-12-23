package org.syncloud.mood.engine.log

data class LogEntry(val level: String, val message: String, val line: String, val error: Throwable?)
