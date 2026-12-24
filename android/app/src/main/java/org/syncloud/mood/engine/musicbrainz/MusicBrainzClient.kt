package org.syncloud.mood.engine.musicbrainz

import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.JsonNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.syncloud.mood.engine.cube.MusicBrainzApi as CubeMusicBrainzApi
import org.syncloud.mood.engine.http.EngineJson
import org.syncloud.mood.engine.http.HttpFetch
import org.syncloud.mood.engine.http.HttpReply
import org.syncloud.mood.engine.http.QueryString
import org.syncloud.mood.engine.http.UrlEscape
import org.syncloud.mood.engine.recommend.MusicBrainzApi
import org.syncloud.mood.engine.textkey.TextKey
import org.syncloud.mood.engine.textkey.Whitespace
import org.syncloud.mood.engine.throttle.Throttle

class MusicBrainzClient(
    baseUrl: String,
    private val userAgent: String,
    private val http: OkHttpClient,
    private val throttle: Throttle,
    private val sleep: suspend (Duration) -> Unit = { delay(it) },
) : MusicBrainzApi, CubeMusicBrainzApi {

    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun recordingsByIsrc(isrc: String): List<Recording> {
        val query = QueryString().set("fmt", "json").set("inc", "artists")
        val response = get("/isrc/" + UrlEscape.pathSegment(isrc), query, IsrcResponse.serializer()) ?: return emptyList()
        return response.recordings
    }

    override suspend fun searchRecordings(artist: String, title: String): List<Recording> {
        val query = QueryString()
            .set("fmt", "json")
            .set("limit", RECORDING_SEARCH_LIMIT.toString())
            .set("query", "recording:\"" + luceneQuoted(title) + "\" AND artist:\"" + luceneQuoted(artist) + "\"")
        val response = get("/recording", query, RecordingSearchResponse.serializer()) ?: throw notFound()
        return response.recordings
    }

    override suspend fun searchArtist(name: String): Artist? {
        val query = QueryString()
            .set("fmt", "json")
            .set("limit", "5")
            .set("query", "artist:\"" + name.replace("\"", "") + "\"")
        val response = get("/artist", query, ArtistSearchResponse.serializer()) ?: throw notFound()
        val want = TextKey.artist(name)
        return response.artists.firstOrNull { it.score >= 90 && TextKey.artist(it.name) == want }
    }

    private fun luceneQuoted(text: String): String = text.replace("\"", "").replace("\\", "")

    private fun notFound(): IllegalStateException = IllegalStateException("musicbrainz: not found")

    private suspend fun <T : Any> get(path: String, query: QueryString, decoder: DeserializationStrategy<T>): T? {
        val target = baseUrl + path + "?" + query.encode()
        var attempt = 1
        while (true) {
            throttle.await()
            val request = Request.Builder()
                .url(target)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .build()
            var failure: IOException? = null
            val reply: HttpReply? = try {
                HttpFetch.fetch(http, request, BODY_LIMIT)
            } catch (e: IOException) {
                failure = e
                null
            }
            val status = reply?.status ?: 0
            val retryable = reply == null || status == 503 || status == 429 || status >= 500
            if (retryable && attempt < MAX_ATTEMPTS && currentCoroutineContext().isActive) {
                sleep(backoff(attempt, retryAfter(reply)))
                attempt++
                continue
            }
            if (reply == null) throw IOException("musicbrainz $path: ${failure?.message}", failure)
            if (status == 404) return null
            val text = reply.text()
            if (status != 200) {
                val body = runCatching { EngineJson.json.decodeFromString(ErrorResponse.serializer(), text) }.getOrDefault(ErrorResponse())
                throw IOException("musicbrainz $path: HTTP $status ${body.error}")
            }
            return try {
                val element = EngineJson.json.parseToJsonElement(text)
                if (element is JsonNull) EngineJson.json.decodeFromString(decoder, "{}") else EngineJson.json.decodeFromJsonElement(decoder, element)
            } catch (e: RuntimeException) {
                throw IllegalStateException("musicbrainz $path: decode: ${e.message}", e)
            }
        }
    }

    private fun retryAfter(reply: HttpReply?): Duration {
        if (reply == null) return Duration.ZERO
        val seconds = Whitespace.trim(reply.header("Retry-After")).toIntOrNull() ?: return Duration.ZERO
        return if (seconds > 0) seconds.seconds else Duration.ZERO
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://musicbrainz.org/ws/2"
        const val MAX_ATTEMPTS = 8
        val MAX_RETRY_WAIT = 5.seconds
        private const val RECORDING_SEARCH_LIMIT = 50
        private const val BODY_LIMIT = 8L shl 20

        fun backoff(attempt: Int, retryAfter: Duration): Duration {
            var wait = (attempt * 750).milliseconds
            if (retryAfter > wait) wait = retryAfter
            return minOf(wait, MAX_RETRY_WAIT)
        }
    }
}
