package org.syncloud.mood.engine.analysis

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch

class EmbedderTest {

    @get:Rule
    val server = MockWebServer()

    private val http = OkHttpClient()

    @Test
    fun embedDownloadsThePreviewAndClassifiesFailures() = runBlocking {
        listOf(
            DownloadCase("preview analysed", 200, "ID3mp3", wantVector = true),
            DownloadCase("forbidden is permanent", 403, "no", wantPermanent = true, wantMessage = "preview no longer available (status 403)"),
            DownloadCase("missing is permanent", 404, "", wantPermanent = true, wantMessage = "preview no longer available (status 404)"),
            DownloadCase("gone is permanent", 410, "", wantPermanent = true, wantMessage = "preview no longer available (status 410)"),
            DownloadCase("server error is retried later", 502, "", wantMessage = "preview download failed (status 502)"),
            DownloadCase("empty preview is permanent", 200, "", wantPermanent = true, wantMessage = "empty preview"),
            DownloadCase("analysis failure is permanent", 200, "ID3mp3", fail = true, wantPermanent = true, wantMessage = "cannot analyse preview: decoder failed"),
        ).forEach { case ->
            server.enqueue(MockResponse().setResponseCode(case.status).setBody(case.body))
            val analyzer = FakeAnalyzer(fail = case.fail)
            val outcome = runCatching { Embedder(analyzer, http, 2, Dispatchers.Default).embed(server.url("/preview.mp3").toString()) }
            if (case.wantVector) {
                val embedding = outcome.getOrThrow()
                assertEquals(case.name, Embedder.MODEL, embedding.model)
                assertEquals(case.name, Embedder.DIMENSIONS, embedding.vector.size)
                assertEquals(case.name, 0.6f, embedding.vector[0])
                assertEquals(case.name, 0.8f, embedding.vector[Embedder.DIMENSIONS - 1])
                assertEquals(case.name, listOf(case.body), analyzer.got.map { it.decodeToString() })
            } else {
                val error = outcome.exceptionOrNull()
                assertTrue("${case.name}: $error", error is EmbedException)
                assertEquals(case.name, case.wantPermanent, (error as EmbedException).permanent)
                assertEquals(case.name, case.wantMessage, error.message)
            }
        }
    }

    @Test
    fun unexpectedVectorSizeIsNotPermanent() = runBlocking {
        server.enqueue(MockResponse().setBody("ID3mp3"))

        val error = runCatching { Embedder(FakeAnalyzer(short = true), http, 1, Dispatchers.Default).embed(server.url("/").toString()) }.exceptionOrNull()

        assertTrue("$error", error != null && error !is EmbedException)
    }

    @Test
    fun aPreviewUrlThatIsNotAWebAddressIsPermanent() = runBlocking {
        val embedder = Embedder(FakeAnalyzer(), http, 1, Dispatchers.Default)

        val scheme = runCatching { embedder.embed("preview:album") }.exceptionOrNull() as EmbedException
        val broken = runCatching { embedder.embed("http://[broken") }.exceptionOrNull() as EmbedException

        assertTrue(scheme.permanent)
        assertTrue(broken.permanent)
        assertEquals("preview url is not a web address: preview:album", scheme.message)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun aRefusedDownloadIsRetriedLater() = runBlocking {
        val error = runCatching { Embedder(FakeAnalyzer(), http, 1, Dispatchers.Default).embed("http://127.0.0.1:1/preview.mp3") }.exceptionOrNull()

        assertTrue("$error", error is EmbedException && !error.permanent)
        assertTrue(error!!.message!!, error.message!!.startsWith("preview download failed: "))
    }

    @Test
    fun embedRunsAnalysesConcurrentlyUpToTheWorkerCount() = runBlocking {
        repeat(12) { server.enqueue(MockResponse().setBody("ID3mp3")) }
        val analyzer = FakeAnalyzer(delayMillis = 50)
        val embedder = Embedder(analyzer, http, 3, Dispatchers.Default)

        List(12) { async(Dispatchers.Default) { embedder.embed(server.url("/").toString()) } }.awaitAll()

        assertEquals(3, analyzer.peak)
    }

    @Test
    fun embedGivesUpWaitingForASlotWhenCancelled() = runBlocking {
        repeat(2) { server.enqueue(MockResponse().setBody("ID3mp3")) }
        val gate = CountDownLatch(1)
        val embedder = Embedder(FakeAnalyzer(gate = gate), http, 1, Dispatchers.Default)
        val holder = async(Dispatchers.Default) { embedder.embed(server.url("/").toString()) }
        while (server.requestCount < 1) Thread.sleep(5)
        Thread.sleep(50)

        val error = runCatching { withTimeout(300) { embedder.embed(server.url("/").toString()) } }.exceptionOrNull()

        gate.countDown()
        holder.await()
        assertTrue("$error", error is TimeoutCancellationException)
    }

    @Test
    fun headsDecodeInContractOrder() = runBlocking {
        val embedder = Embedder(FakeAnalyzer(), http, 1, Dispatchers.Default)

        val scores = embedder.heads(listOf(FloatArray(Embedder.DIMENSIONS), FloatArray(Embedder.DIMENSIONS)))

        assertEquals(2, scores.size)
        val s = scores[1]
        val got = listOf(s.relaxed, s.aggressive, s.happy, s.sad, s.danceability, s.acoustic, s.electronic, s.instrumental)
        got.forEachIndexed { i, v -> assertEquals("head $i", (i + 1) / 10f, v.toFloat()) }
        assertTrue(runCatching { embedder.heads(listOf(floatArrayOf(1f, 2f))) }.isFailure)
    }
}
