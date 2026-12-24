package org.syncloud.mood.store

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.engine.http.EngineJson
import org.syncloud.mood.engine.spotify.ArtistPage
import org.syncloud.mood.engine.spotify.CreatePlaylistRequest
import org.syncloud.mood.engine.spotify.DeviceList
import org.syncloud.mood.engine.spotify.ErrorBody
import org.syncloud.mood.engine.spotify.ErrorDetail
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.PlayHistoryPage
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.PlaylistItemsRequest
import org.syncloud.mood.engine.spotify.PlaylistPage
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.SavedTrackPage
import org.syncloud.mood.engine.spotify.SearchResponse
import org.syncloud.mood.engine.spotify.SnapshotResponse
import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.spotify.TrackPage
import java.time.Duration
import java.time.Instant

class FakeSpotifyApi(
    private val catalogue: FakeCatalogue,
    private val account: FakeAccount,
    private val shapes: SpotifyShapes,
    private val now: () -> Instant,
) : Route {

    private val library: List<Song> = catalogue.songs.filter { it.saved }.sortedBy { it.savedDaysAgo }

    override fun answer(request: RecordedRequest): MockResponse? {
        val url = request.requestUrl ?: return null
        val path = url.encodedPath
        if (!path.startsWith(PREFIX)) return null
        val token = request.getHeader("Authorization").orEmpty().removePrefix("Bearer ")
        if (!account.knows(token)) {
            return Replies.json(ErrorBody.serializer(), ErrorBody(ErrorDetail(401, "Invalid access token")), status = 401)
        }
        val route = path.removePrefix(PREFIX)
        val method = request.method.orEmpty()
        return when {
            method == "GET" && route == "/me/tracks" -> saved(url.queryParameter("offset")?.toInt() ?: 0, url.queryParameter("limit")?.toInt() ?: PAGE)
            method == "GET" && route == "/me/top/tracks" -> topTracks(url.queryParameter("time_range").orEmpty())
            method == "GET" && route == "/me/top/artists" -> topArtists()
            method == "GET" && route == "/me/player/recently-played" -> recent()
            method == "GET" && route == "/me/player/devices" -> Replies.json(DeviceList.serializer(), DeviceList())
            method == "GET" && route == "/search" -> search(url.queryParameter("q").orEmpty(), url.queryParameter("limit")?.toInt() ?: SEARCH_LIMIT)
            method == "GET" && route.startsWith("/tracks/") -> track(route.removePrefix("/tracks/"))
            method == "GET" && route == "/me/playlists" -> Replies.json(PlaylistPage.serializer(), PlaylistPage(account.playlists().map(shapes::playlist)))
            method == "POST" && route == "/me/playlists" -> create(request)
            route.startsWith("/playlists/") && route.endsWith("/items") -> items(request, route.removePrefix("/playlists/").removeSuffix("/items"))
            method == "GET" && route == "/me/library/contains" -> contains(url.queryParameter("uris").orEmpty())
            else -> null
        }
    }

    private fun saved(offset: Int, limit: Int): MockResponse {
        val page = library.drop(offset).take(limit).map { song ->
            SavedTrack(addedAt = now().minus(Duration.ofDays(song.savedDaysAgo!!.toLong())), track = shapes.track(song))
        }
        return Replies.json(SavedTrackPage.serializer(), SavedTrackPage(page, next = "", total = library.size))
    }

    private fun topTracks(range: String): MockResponse {
        val tracks = when (range) {
            "short_term" -> library.filter { it.savedDaysAgo!! < SHORT_DAYS }
            "long_term" -> library.filter { it.savedDaysAgo!! > LONG_DAYS }
            else -> library.sortedByDescending { it.rank }
        }
        return Replies.json(TrackPage.serializer(), TrackPage(tracks.map(shapes::track), total = tracks.size))
    }

    private fun topArtists(): MockResponse {
        val artists = library.groupBy { it.artist }.entries.sortedByDescending { it.value.size }.map { shapes.artist(it.key) }
        return Replies.json(ArtistPage.serializer(), ArtistPage(artists))
    }

    private fun recent(): MockResponse {
        val played = RECENT_DAYS.mapIndexed { i, days -> PlayHistory(shapes.track(library[i * 2]), now().minus(Duration.ofDays(days))) }
        return Replies.json(PlayHistoryPage.serializer(), PlayHistoryPage(played))
    }

    private fun search(query: String, limit: Int): MockResponse {
        val found = when {
            query.startsWith("isrc:") -> listOfNotNull(catalogue.byIsrc(query.removePrefix("isrc:")))
            else -> FIELDS.find(query)?.let { catalogue.find(it.groupValues[2], it.groupValues[1]) } ?: catalogue.search(query)
        }
        return Replies.json(SearchResponse.serializer(), SearchResponse(TrackPage(found.take(limit).map(shapes::track), total = found.size)))
    }

    private fun track(id: String): MockResponse {
        val song = catalogue.bySpotifyId(id)
            ?: return Replies.json(ErrorBody.serializer(), ErrorBody(ErrorDetail(404, "Non existing id")), status = 404)
        return Replies.json(Track.serializer(), shapes.track(song))
    }

    private fun create(request: RecordedRequest): MockResponse {
        val body = EngineJson.json.decodeFromString(CreatePlaylistRequest.serializer(), request.body.readUtf8())
        return Replies.json(Playlist.serializer(), shapes.playlist(account.createPlaylist(body.name)), status = 201)
    }

    private fun items(request: RecordedRequest, id: String): MockResponse {
        val uris = EngineJson.json.decodeFromString(PlaylistItemsRequest.serializer(), request.body.readUtf8()).uris
        val done = when (request.method) {
            "PUT" -> account.replaceItems(id, uris)
            "POST" -> account.appendItems(id, uris)
            else -> return Replies.status(405)
        }
        if (!done) return Replies.json(ErrorBody.serializer(), ErrorBody(ErrorDetail(404, "Not found")), status = 404)
        return Replies.json(SnapshotResponse.serializer(), SnapshotResponse("snapshot-$id-${uris.size}"), status = if (request.method == "POST") 201 else 200)
    }

    private fun contains(uris: String): MockResponse {
        val answers = uris.split(',').filter { it.isNotBlank() }.map(account::contains)
        return Replies.json(ListSerializer(Boolean.serializer()), answers)
    }

    private companion object {
        const val PREFIX = "/v1"
        const val PAGE = 50
        const val SEARCH_LIMIT = 10
        const val SHORT_DAYS = 60
        const val LONG_DAYS = 100
        val RECENT_DAYS = longArrayOf(2, 3, 5)
        val FIELDS = Regex("track:\"([^\"]*)\"\\s+artist:\"([^\"]*)\"")
    }
}
