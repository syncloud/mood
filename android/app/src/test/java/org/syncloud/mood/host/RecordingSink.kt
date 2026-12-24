package org.syncloud.mood.host

class RecordingSink : LogSink {

    val lines = mutableListOf<SinkLine>()

    override fun write(priority: Int, tag: String, message: String, error: Throwable?) {
        lines += SinkLine(priority, tag, message, error)
    }
}
