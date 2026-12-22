package org.syncloud.mood.engine.http

class QueryString {

    private val values = sortedMapOf<String, String>()

    fun set(key: String, value: String): QueryString {
        values[key] = value
        return this
    }

    fun isEmpty(): Boolean = values.isEmpty()

    fun encode(): String = values.entries.joinToString("&") { UrlEscape.query(it.key) + "=" + UrlEscape.query(it.value) }
}
