package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.ReleaseYear
import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.store.LibraryTable
import org.syncloud.mood.engine.textkey.TextKey
import org.syncloud.mood.engine.time.Instants
import java.time.Instant
import kotlin.math.exp
import kotlin.math.max

class LibrarySync(
    private val spotify: SpotifyApi,
    private val library: LibraryTable,
    private val limit: Int,
    private val now: () -> Instant,
    private val log: EngineLog,
) {

    suspend fun sync(): Profile {
        val saved = spotify.savedTracks(limit)
        val seeds = LinkedHashMap<String, Seed>()
        fun add(t: Track, weight: Double) {
            if (!t.playable()) return
            val seed = seeds[t.uri] ?: Seed(uri = t.uri, name = t.name, artist = t.firstArtist(), isrc = t.externalIds.isrc, durationMs = t.durationMs)
            seeds[t.uri] = seed.copy(weight = seed.weight + weight)
        }
        val current = now()
        val tracks = ArrayList<LibraryTrack>(saved.size)
        for (item in saved) {
            val ageDays = max(Instants.hoursBetween(item.addedAt, current) / 24, 0.0)
            val weight = 0.3 + exp(-ageDays / 365)
            add(item.track, weight)
            if (item.track.playable()) {
                tracks += LibraryTrack(
                    uri = item.track.uri,
                    name = item.track.name,
                    artist = item.track.firstArtist(),
                    isrc = item.track.externalIds.isrc,
                    durationMs = item.track.durationMs,
                    addedAt = item.addedAt,
                    weight = weight,
                    releaseYear = ReleaseYear.of(item.track.album.releaseDate),
                )
            }
        }
        val artistWeights = LinkedHashMap<String, ArtistRef>()
        fun addArtist(name: String, weight: Double) {
            val key = TextKey.artist(name)
            if (key.isEmpty()) return
            val ref = artistWeights[key] ?: ArtistRef(name = name)
            artistWeights[key] = ref.copy(weight = ref.weight + weight)
        }
        for (range in RANGES) {
            val tops = attempt("top tracks unavailable", range.name) { spotify.topTracks(range.name) }
            for (t in tops) add(t, range.weight)
            val artists = attempt("top artists unavailable", range.name) { spotify.topArtists(range.name) }
            for (a in artists) addArtist(a.name, range.weight)
        }
        val history = try {
            spotify.recentlyPlayed()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("recently played unavailable", "error", e)
            emptyList()
        }
        val recent = ArrayList<Track>(history.size)
        for (h in history) {
            recent += h.track
            add(h.track, 0.2)
        }
        library.replace(tracks)
        return Profile(
            seeds = seeds.values.sortedWith { a, b -> Weights.compareDescending(a.weight, b.weight) },
            artists = artistWeights.values.sortedWith { a, b -> Weights.compareDescending(a.weight, b.weight) },
            library = tracks,
            recent = recent,
        )
    }

    private suspend fun <T> attempt(message: String, range: String, block: suspend () -> List<T>): List<T> =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn(message, "range", range, "error", e)
            emptyList()
        }

    private companion object {
        val RANGES = listOf(TimeRange("short_term", 1.5), TimeRange("medium_term", 1.0), TimeRange("long_term", 0.6))
    }
}
