package org.syncloud.mood.engine.spotify

import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.syncloud.mood.engine.cube.SpotifyApi as CubeSpotifyApi
import org.syncloud.mood.engine.http.EngineJson
import org.syncloud.mood.engine.http.HttpFetch
import org.syncloud.mood.engine.http.HttpReply
import org.syncloud.mood.engine.http.QueryString
import org.syncloud.mood.engine.http.UrlEscape
import org.syncloud.mood.engine.recommend.SpotifyApi
import org.syncloud.mood.engine.textkey.Whitespace

class SpotifyClient(
    baseUrl: String,
    private val http: OkHttpClient,
    private val tokens: AccessTokenProvider,
    private val sleep: suspend (Duration) -> Unit = { delay(it) },
) : SpotifyApi, CubeSpotifyApi {

    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun savedTracks(limit: Int): List<SavedTrack> {
        val tracks = mutableListOf<SavedTrack>()
        var offset = 0
        while (offset < limit) {
            val query = QueryString().set("limit", SAVED_TRACKS_PAGE.toString()).set("offset", offset.toString())
            val page = call("GET", "/me/tracks", query, null, SavedTrackPage.serializer()) ?: SavedTrackPage()
            tracks += page.items
            if (page.next == "" || page.items.isEmpty()) break
            offset += SAVED_TRACKS_PAGE
        }
        return if (tracks.size > limit) tracks.subList(0, limit).toList() else tracks
    }

    override suspend fun topTracks(timeRange: String): List<Track> {
        val query = QueryString().set("time_range", timeRange).set("limit", "50")
        return (call("GET", "/me/top/tracks", query, null, TrackPage.serializer()) ?: TrackPage()).items
    }

    override suspend fun topArtists(timeRange: String): List<Artist> {
        val query = QueryString().set("time_range", timeRange).set("limit", "50")
        return (call("GET", "/me/top/artists", query, null, ArtistPage.serializer()) ?: ArtistPage()).items
    }

    override suspend fun recentlyPlayed(): List<PlayHistory> {
        val query = QueryString().set("limit", "50")
        return (call("GET", "/me/player/recently-played", query, null, PlayHistoryPage.serializer()) ?: PlayHistoryPage()).items
    }

    override suspend fun searchTracks(query: String, limit: Int): List<Track> {
        val values = QueryString()
            .set("q", query)
            .set("type", "track")
            .set("limit", minOf(maxOf(limit, 1), 10).toString())
        return (call("GET", "/search", values, null, SearchResponse.serializer()) ?: SearchResponse()).tracks.items
    }

    override suspend fun track(id: String): Track =
        call("GET", "/tracks/" + UrlEscape.pathSegment(id), QueryString(), null, Track.serializer()) ?: Track()

    override suspend fun myPlaylists(): List<Playlist> {
        val playlists = mutableListOf<Playlist>()
        var offset = 0
        while (offset < 1000) {
            val query = QueryString().set("limit", "50").set("offset", offset.toString())
            val page = call("GET", "/me/playlists", query, null, PlaylistPage.serializer()) ?: PlaylistPage()
            playlists += page.items
            if (page.next == "" || page.items.isEmpty()) break
            offset += 50
        }
        return playlists
    }

    override suspend fun createPlaylist(name: String, description: String): Playlist {
        val body = EngineJson.json.encodeToString(CreatePlaylistRequest.serializer(), CreatePlaylistRequest(name, description, false))
        val playlist = call("POST", "/me/playlists", QueryString(), body, Playlist.serializer())
        if (playlist == null || playlist.id.isEmpty()) throw IllegalStateException("spotify POST /me/playlists: the reply names no playlist")
        return playlist
    }

    override suspend fun replacePlaylistItems(playlistId: String, uris: List<String>) {
        val path = "/playlists/" + UrlEscape.pathSegment(playlistId) + "/items"
        val first = uris.subList(0, minOf(uris.size, PLAYLIST_CHUNK))
        call("PUT", path, QueryString(), items(first), SnapshotResponse.serializer())
        var start = PLAYLIST_CHUNK
        while (start < uris.size) {
            val chunk = uris.subList(start, minOf(uris.size, start + PLAYLIST_CHUNK))
            call("POST", path, QueryString(), items(chunk), SnapshotResponse.serializer())
            start += PLAYLIST_CHUNK
        }
    }

    override suspend fun libraryContains(uris: List<String>): List<Boolean> {
        val result = mutableListOf<Boolean>()
        var start = 0
        while (start < uris.size) {
            val chunk = uris.subList(start, minOf(uris.size, start + LIBRARY_CHUNK))
            val query = QueryString().set("uris", chunk.joinToString(","))
            result += call("GET", "/me/library/contains", query, null, BOOLEANS) ?: emptyList()
            start += LIBRARY_CHUNK
        }
        return result
    }

    override suspend fun devices(): List<Device> =
        (call("GET", "/me/player/devices", QueryString(), null, DeviceList.serializer()) ?: DeviceList()).devices

    override suspend fun playTracks(deviceId: String, uris: List<String>) {
        val query = QueryString()
        if (deviceId != "") query.set("device_id", deviceId)
        val body = EngineJson.json.encodeToString(PlayRequest.serializer(), PlayRequest(uris))
        call<Unit>("PUT", "/me/player/play", query, body, null)
    }

    private fun items(uris: List<String>): String =
        EngineJson.json.encodeToString(PlaylistItemsRequest.serializer(), PlaylistItemsRequest(uris.toList()))

    private suspend fun <T> call(method: String, path: String, query: QueryString, payload: String?, decoder: DeserializationStrategy<T>?): T? {
        var target = baseUrl + path
        if (!query.isEmpty()) target += "?" + query.encode()
        val idempotent = method in IDEMPOTENT
        var attempt = 1
        while (true) {
            val token = tokens.token()
            val request = Request.Builder()
                .url(target)
                .header("Authorization", "Bearer $token")
                .method(method, body(method, payload))
                .build()
            val reply: HttpReply = try {
                HttpFetch.fetch(http, request, BODY_LIMIT)
            } catch (e: IOException) {
                if (idempotent && attempt < MAX_ATTEMPTS && currentCoroutineContext().isActive) {
                    sleep(attempt.seconds)
                    attempt++
                    continue
                }
                throw IOException("spotify $method $path: ${e.message}", e)
            }
            if (reply.status == 429 && attempt < MAX_ATTEMPTS) {
                val wait = retryAfter(reply.header("Retry-After"))
                if (wait > MAX_RETRY_AFTER) throw apiError(path, reply)
                sleep(wait)
                attempt++
                continue
            }
            if (reply.status >= 500 && idempotent && attempt < MAX_ATTEMPTS) {
                sleep((attempt * 2).seconds)
                attempt++
                continue
            }
            if (reply.status >= 300) throw apiError(path, reply)
            val text = reply.text()
            if (decoder == null || reply.status == 204 || Whitespace.trim(text).isEmpty()) return null
            return try {
                val element = EngineJson.json.parseToJsonElement(text)
                if (element is JsonNull) null else EngineJson.json.decodeFromJsonElement(decoder, element)
            } catch (e: RuntimeException) {
                throw IllegalStateException("spotify $method $path: decode: ${e.message}", e)
            }
        }
    }

    private fun body(method: String, payload: String?): RequestBody? = when {
        payload != null -> payload.encodeToByteArray().toRequestBody(JSON)
        method == "POST" || method == "PUT" -> ByteArray(0).toRequestBody(null)
        else -> null
    }

    private fun apiError(path: String, reply: HttpReply): SpotifyApiException {
        val text = reply.text()
        val body = runCatching { EngineJson.json.decodeFromString(ErrorBody.serializer(), text) }.getOrDefault(ErrorBody())
        val message = body.error.message.ifEmpty { Whitespace.trim(text) }
        return SpotifyApiException(reply.status, message, body.error.reason, path)
    }

    private fun retryAfter(header: String): Duration {
        val seconds = Whitespace.trim(header).toIntOrNull()
        if (seconds == null || seconds < 1) return 5.seconds
        return seconds.seconds
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.spotify.com/v1"
        private const val MAX_ATTEMPTS = 5
        private const val PLAYLIST_CHUNK = 100
        private const val LIBRARY_CHUNK = 40
        private const val SAVED_TRACKS_PAGE = 50
        private const val BODY_LIMIT = 16L shl 20
        private val MAX_RETRY_AFTER = 120.seconds
        private val JSON = "application/json".toMediaType()
        private val BOOLEANS = ListSerializer(Boolean.serializer())
        private val IDEMPOTENT = setOf("GET", "PUT", "DELETE")
    }
}
