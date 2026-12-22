package org.syncloud.mood.engine.deezer

import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.JsonNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.syncloud.mood.engine.cube.DeezerApi as CubeDeezerApi
import org.syncloud.mood.engine.http.EngineJson
import org.syncloud.mood.engine.http.HttpFetch
import org.syncloud.mood.engine.http.HttpReply
import org.syncloud.mood.engine.http.QueryString
import org.syncloud.mood.engine.http.UrlEscape
import org.syncloud.mood.engine.recommend.DeezerApi
import org.syncloud.mood.engine.textkey.TextKey
import org.syncloud.mood.engine.textkey.Unquote
import org.syncloud.mood.engine.throttle.Throttle

class DeezerClient(
    baseUrl: String,
    private val http: OkHttpClient,
    private val throttle: Throttle,
    private val sleep: suspend (Duration) -> Unit = { delay(it) },
) : DeezerApi, CubeDeezerApi {

    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun searchTrack(artist: String, title: String, limit: Int): List<Track> {
        val query = QueryString()
            .set("q", "artist:\"${Unquote.of(artist)}\" track:\"${Unquote.of(title)}\"")
            .set("limit", limit.toString())
        val first = get("/search", query, TrackList.serializer()) ?: TrackList()
        if (first.data.isNotEmpty()) return first.data
        query.set("q", Unquote.of(artist) + " " + Unquote.of(title))
        return (get("/search", query, TrackList.serializer()) ?: TrackList()).data
    }

    override suspend fun trackByIsrc(isrc: String): Track? {
        val track = try {
            get("/track/isrc:" + UrlEscape.pathSegment(isrc), QueryString(), Track.serializer()) ?: Track()
        } catch (e: DeezerApiException) {
            if (e.code == CODE_NOT_FOUND) return null
            throw e
        }
        return if (track.id != 0L) track else null
    }

    override suspend fun track(id: Long): Track = get("/track/$id", QueryString(), Track.serializer()) ?: Track()

    override suspend fun searchArtist(name: String): Artist? {
        val query = QueryString().set("q", Unquote.of(name)).set("limit", "5")
        val list = get("/search/artist", query, ArtistList.serializer()) ?: ArtistList()
        val want = TextKey.artist(name)
        return list.data.firstOrNull { TextKey.artist(it.name) == want }
    }

    override suspend fun relatedArtists(artistId: Long, limit: Int): List<Artist> {
        val query = QueryString().set("limit", limit.toString())
        return (get("/artist/$artistId/related", query, ArtistList.serializer()) ?: ArtistList()).data
    }

    override suspend fun topTracks(artistId: Long, limit: Int): List<Track> {
        val query = QueryString().set("limit", limit.toString())
        return (get("/artist/$artistId/top", query, TrackList.serializer()) ?: TrackList()).data
    }

    private suspend fun <T> get(path: String, query: QueryString, decoder: DeserializationStrategy<T>): T? {
        var target = baseUrl + path
        if (!query.isEmpty()) target += "?" + query.encode()
        var attempt = 1
        while (true) {
            throttle.await()
            val reply: HttpReply = try {
                HttpFetch.fetch(http, Request.Builder().url(target).build(), BODY_LIMIT)
            } catch (e: IOException) {
                if (attempt < 3 && currentCoroutineContext().isActive) {
                    sleep(attempt.seconds)
                    attempt++
                    continue
                }
                throw IOException("deezer $path: ${e.message}", e)
            }
            if (reply.status >= 500) {
                if (attempt < 3 && currentCoroutineContext().isActive) {
                    sleep(attempt.seconds)
                    attempt++
                    continue
                }
                throw IOException("deezer $path: HTTP ${reply.status}")
            }
            if (reply.status != 200) throw IOException("deezer $path: HTTP ${reply.status}")
            val text = reply.text()
            val envelope = runCatching { EngineJson.json.decodeFromString(ErrorEnvelope.serializer(), text) }.getOrNull()
            val error = envelope?.error
            if (error != null) {
                if (error.code == CODE_QUOTA && attempt < 4) {
                    sleep(5.seconds)
                    attempt++
                    continue
                }
                throw DeezerApiException(error.type, error.message, error.code)
            }
            return try {
                val element = EngineJson.json.parseToJsonElement(text)
                if (element is JsonNull) null else EngineJson.json.decodeFromJsonElement(decoder, element)
            } catch (e: RuntimeException) {
                throw IllegalStateException("deezer $path: decode: ${e.message}", e)
            }
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.deezer.com"
        private const val CODE_QUOTA = 4
        private const val CODE_NOT_FOUND = 800
        private const val BODY_LIMIT = 8L shl 20
    }
}
