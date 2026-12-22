package org.syncloud.mood.engine.textkey

import java.util.regex.Pattern

object TextKey {

    private val bracketed = Pattern.compile("[\\t\\n\\f\\r ]*[(\\[][^)\\]]*[)\\]]")
    private val dashed = Pattern.compile("[\\t\\n\\f\\r ]+-[\\t\\n\\f\\r ]+[^\\n]*\\z")
    private val featuring = Pattern.compile(
        "[\\t\\n\\f\\r ]+(?:[Ff][Ee][Aa][Tt]\\.?|[Ff][Tt]\\.?|[Ff][Ee][Aa][Tt][Uu][Rr][Ii][Nn][Gg])[\\t\\n\\f\\r ]+[^\\n]*\\z",
    )

    fun title(title: String): String {
        val stripped = strip(featuring, strip(dashed, strip(bracketed, title)))
        val key = compact(stripped)
        return key.ifEmpty { compact(title) }
    }

    fun artist(artist: String): String {
        val key = compact(strip(featuring, artist))
        return key.ifEmpty { compact(artist) }
    }

    fun track(artist: String, title: String): String = artist(artist) + "|" + title(title)

    private fun strip(pattern: Pattern, text: String): String = pattern.matcher(text).replaceAll("")

    private fun compact(text: String): String {
        val lower = SimpleCase.lower(text)
        val out = StringBuilder(lower.length)
        var i = 0
        while (i < lower.length) {
            val cp = lower.codePointAt(i)
            if (Character.isLetter(cp) || Character.isDigit(cp)) out.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        return out.toString()
    }
}
