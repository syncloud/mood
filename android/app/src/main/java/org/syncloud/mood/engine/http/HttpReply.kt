package org.syncloud.mood.engine.http

import okhttp3.Headers

class HttpReply(val status: Int, val headers: Headers, val body: ByteArray) {

    fun header(name: String): String = headers[name].orEmpty()

    fun text(): String = body.decodeToString()
}
