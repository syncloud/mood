package org.syncloud.mood.engine.listenbrainz

import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.syncloud.mood.engine.http.EngineJson
import org.syncloud.mood.engine.http.HttpFetch
import org.syncloud.mood.engine.http.HttpReply
import org.syncloud.mood.engine.http.QueryString
import org.syncloud.mood.engine.recommend.ListenBrainzApi
import org.syncloud.mood.engine.textkey.Whitespace
import org.syncloud.mood.engine.throttle.Throttle

class ListenBrainzClient(
    labsUrl: String,
    private val userAgent: String,
    private val http: OkHttpClient,
    private val throttle: Throttle,
    private val sleep: suspend (Duration) -> Unit = { delay(it) },
) : ListenBrainzApi {

    private val labsUrl = labsUrl.trimEnd('/')

    override suspend fun similarRecordings(recordingMbid: String): List<SimilarRecording> {
        val query = QueryString().set("recording_mbids", recordingMbid).set("algorithm", SIMILAR_RECORDINGS_ALGORITHM)
        return get("$labsUrl/similar-recordings/json?" + query.encode(), SimilarRecording.serializer())
    }

    override suspend fun similarArtists(artistMbid: String): List<SimilarArtist> {
        val query = QueryString().set("artist_mbids", artistMbid).set("algorithm", SIMILAR_ARTISTS_ALGORITHM)
        return get("$labsUrl/similar-artists/json?" + query.encode(), SimilarArtist.serializer())
    }

    override suspend fun spotifyIds(recordingMbid: String): List<String> {
        val query = QueryString().set("recording_mbid", recordingMbid)
        return get("$labsUrl/spotify-id-from-mbid/json?" + query.encode(), SpotifyMapping.serializer())
            .flatMap { it.spotifyTrackIds }
    }

    private suspend fun <T> get(target: String, item: KSerializer<T>): List<T> {
        var attempt = 1
        while (true) {
            throttle.await()
            val request = Request.Builder().url(target).header("User-Agent", userAgent).build()
            var failure: IOException? = null
            val reply: HttpReply? = try {
                HttpFetch.fetch(http, request, BODY_LIMIT)
            } catch (e: IOException) {
                failure = e
                null
            }
            val status = reply?.status ?: 0
            val retryable = reply == null || status == 429 || status >= 500
            if (retryable && attempt < 4 && currentCoroutineContext().isActive) {
                sleep((attempt * 2).seconds)
                attempt++
                continue
            }
            if (reply == null) throw IOException("listenbrainz: ${failure?.message}", failure)
            if (status == 404 || status == 204) return emptyList()
            if (status != 200) {
                val head = reply.body.copyOf(minOf(reply.body.size, 200)).decodeToString()
                throw IOException("listenbrainz ${target.substringBefore('?')}: HTTP $status ${Whitespace.trim(head)}")
            }
            return try {
                val element = EngineJson.json.parseToJsonElement(reply.text())
                if (element is JsonNull) emptyList() else EngineJson.json.decodeFromJsonElement(ListSerializer(item), element)
            } catch (e: RuntimeException) {
                throw IllegalStateException("listenbrainz: decode: ${e.message}", e)
            }
        }
    }

    companion object {
        const val DEFAULT_LABS_URL = "https://labs.api.listenbrainz.org"
        const val SIMILAR_RECORDINGS_ALGORITHM = "session_based_days_9000_session_300_contribution_5_threshold_15_limit_50_skip_30"
        const val SIMILAR_ARTISTS_ALGORITHM = "session_based_days_7500_session_300_contribution_5_threshold_10_limit_100_filter_True_skip_30"
        private const val BODY_LIMIT = 8L shl 20
    }
}
