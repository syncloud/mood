package org.syncloud.mood.store

import kotlinx.serialization.SerializationStrategy
import okhttp3.mockwebserver.MockResponse
import okio.Buffer
import org.syncloud.mood.engine.http.EngineJson

object Replies {

    fun <T> json(serializer: SerializationStrategy<T>, value: T, status: Int = 200): MockResponse =
        MockResponse()
            .setResponseCode(status)
            .setHeader("Content-Type", "application/json; charset=utf-8")
            .setBody(EngineJson.json.encodeToString(serializer, value))

    fun bytes(contentType: String, body: ByteArray): MockResponse =
        MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", contentType)
            .setBody(Buffer().write(body))

    fun redirect(location: String): MockResponse =
        MockResponse()
            .setResponseCode(302)
            .setHeader("Location", location)

    fun status(code: Int): MockResponse = MockResponse().setResponseCode(code)
}
