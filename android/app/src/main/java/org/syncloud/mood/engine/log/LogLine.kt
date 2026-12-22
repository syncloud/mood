package org.syncloud.mood.engine.log

object LogLine {

    fun format(message: String, fields: Array<out Any?>): String {
        val line = StringBuilder(message)
        var i = 0
        while (i < fields.size) {
            line.append(' ').append(fields[i])
            if (i + 1 < fields.size) line.append('=').append(value(fields[i + 1]))
            i += 2
        }
        return line.toString()
    }

    fun error(fields: Array<out Any?>): Throwable? = fields.firstNotNullOfOrNull { it as? Throwable }

    private fun value(field: Any?): String = when (field) {
        is Throwable -> field.message ?: field.javaClass.simpleName
        else -> field.toString()
    }
}
