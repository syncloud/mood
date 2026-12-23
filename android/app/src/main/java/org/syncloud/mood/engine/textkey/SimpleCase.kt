package org.syncloud.mood.engine.textkey

object SimpleCase {

    fun lower(text: String): String = map(text) { Character.toLowerCase(it) }

    fun upper(text: String): String = map(text) { Character.toUpperCase(it) }

    private inline fun map(text: String, convert: (Int) -> Int): String {
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            out.appendCodePoint(convert(cp))
            i += Character.charCount(cp)
        }
        return out.toString()
    }
}
