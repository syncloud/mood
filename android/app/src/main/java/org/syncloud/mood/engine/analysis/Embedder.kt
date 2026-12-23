package org.syncloud.mood.engine.analysis

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.syncloud.mood.engine.cube.HeadsApi
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.http.BodyTooLargeException
import org.syncloud.mood.engine.http.HttpFetch
import org.syncloud.mood.engine.recommend.EmbedderApi
import java.io.IOException

class Embedder(
    private val analyzer: Analyzer,
    private val http: OkHttpClient,
    workers: Int,
    private val compute: CoroutineDispatcher,
) : EmbedderApi, HeadsApi {

    private val slots = Semaphore(maxOf(1, workers))

    override suspend fun embed(previewUrl: String): Embedding {
        val mp3 = download(previewUrl)
        val vector = slots.withPermit {
            try {
                withContext(compute) { analyzer.embed(mp3) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw EmbedException(true, "cannot analyse preview: " + Failures.message(e))
            }
        }
        check(vector.size == DIMENSIONS) { "analyzer returned ${vector.size} values, want $DIMENSIONS" }
        return Embedding(vector, MODEL)
    }

    override suspend fun heads(vectors: List<FloatArray>): List<HeadScores> {
        val out = ArrayList<HeadScores>(vectors.size)
        for (v in vectors) {
            currentCoroutineContext().ensureActive()
            val s = try {
                withContext(compute) { analyzer.heads(v) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw Failures.wrap("heads", e)
            }
            check(s.size == HEAD_COUNT) { "heads: analyzer returned ${s.size} values, want $HEAD_COUNT" }
            out += HeadScores(
                relaxed = s[0].toDouble(),
                aggressive = s[1].toDouble(),
                happy = s[2].toDouble(),
                sad = s[3].toDouble(),
                danceability = s[4].toDouble(),
                acoustic = s[5].toDouble(),
                electronic = s[6].toDouble(),
                instrumental = s[7].toDouble(),
            )
        }
        return out
    }

    private suspend fun download(previewUrl: String): ByteArray {
        val url = previewUrl.toHttpUrlOrNull() ?: throw EmbedException(true, "preview url is not a web address: $previewUrl")
        val reply = try {
            HttpFetch.fetch(http, Request.Builder().url(url).get().build(), MAX_PREVIEW_BYTES)
        } catch (e: BodyTooLargeException) {
            throw EmbedException(true, "preview is larger than ${e.limit} bytes")
        } catch (e: IOException) {
            throw EmbedException(false, "preview download failed: " + Failures.message(e))
        }
        when (reply.status) {
            200 -> Unit
            403, 404, 410 -> throw EmbedException(true, "preview no longer available (status ${reply.status})")
            else -> throw EmbedException(false, "preview download failed (status ${reply.status})")
        }
        if (reply.body.isEmpty()) throw EmbedException(true, "empty preview")
        return reply.body
    }

    companion object {
        const val MODEL = "discogs-effnet-bs64-1"
        const val DIMENSIONS = 1280
        const val HEAD_COUNT = 8
        private const val MAX_PREVIEW_BYTES = 16L shl 20
    }
}
