package org.syncloud.mood.host

data class SinkLine(val priority: Int, val tag: String, val message: String, val error: Throwable?)
