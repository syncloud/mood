package org.syncloud.mood.engine.http

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HttpFetchTest {

    @get:Rule
    val server = MockWebServer()

    private suspend fun fetch(limit: Long): Result<HttpReply> =
        runCatching { HttpFetch.fetch(OkHttpClient(), Request.Builder().url(server.url("/")).build(), limit) }

    @Test
    fun aBodyOfExactlyTheLimitIsReadWhole() = runBlocking {
        server.enqueue(MockResponse().setBody("0123456789"))

        val reply = fetch(10).getOrThrow()

        assertEquals("0123456789", reply.text())
    }

    @Test
    fun aBodyOverTheLimitFailsInsteadOfBeingCutOff() = runBlocking {
        server.enqueue(MockResponse().setBody("0123456789A"))

        val error = fetch(10).exceptionOrNull()

        assertTrue("$error", error is BodyTooLargeException)
        assertEquals(10L, (error as BodyTooLargeException).limit)
    }

    @Test
    fun aLargeBodyIsReadAcrossChunks() = runBlocking {
        val body = "x".repeat(50_000)
        server.enqueue(MockResponse().setBody(body))

        val reply = fetch(50_000).getOrThrow()

        assertEquals(body, reply.text())
    }
}
