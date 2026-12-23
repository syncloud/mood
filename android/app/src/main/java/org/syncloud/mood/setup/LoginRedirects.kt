package org.syncloud.mood.setup

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder

object LoginRedirects {

    fun parse(data: String): LoginRedirect? {
        val query = try {
            URI(data).rawQuery.orEmpty()
        } catch (e: URISyntaxException) {
            return null
        }
        val pairs = try {
            query.split('&')
                .filter { it.isNotEmpty() }
                .map { it.split('=', limit = 2) }
                .map { decode(it[0]) to decode(it.getOrElse(1) { "" }) }
        } catch (e: IllegalArgumentException) {
            return null
        }
        fun value(name: String): String = pairs.firstOrNull { it.first == name }?.second.orEmpty()
        return LoginRedirect(error = value("error"), code = value("code"), state = value("state"))
    }

    private fun decode(text: String): String = URLDecoder.decode(text.replace("+", "%2B"), "UTF-8")
}
