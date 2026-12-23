package org.syncloud.mood.engine.textkey

object Unquote {

    fun of(text: String): String = Whitespace.trim(text.replace("\"", ""))
}
