package org.syncloud.mood.engine.http

object UrlEscape {

    private const val HEX = "0123456789ABCDEF"

    fun query(text: String): String = escape(text, spaceAsPlus = true) { c -> unreserved(c) }

    fun pathSegment(text: String): String = escape(text, spaceAsPlus = false) { c ->
        unreserved(c) || c == '$' || c == '&' || c == '+' || c == ':' || c == '=' || c == '@'
    }

    private inline fun escape(text: String, spaceAsPlus: Boolean, keep: (Char) -> Boolean): String {
        val out = StringBuilder()
        for (byte in text.encodeToByteArray()) {
            val value = byte.toInt() and 0xff
            val c = value.toChar()
            when {
                value < 0x80 && keep(c) -> out.append(c)
                c == ' ' && spaceAsPlus -> out.append('+')
                else -> out.append('%').append(HEX[value shr 4]).append(HEX[value and 0x0f])
            }
        }
        return out.toString()
    }

    private fun unreserved(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~'
}
