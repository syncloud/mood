package org.syncloud.mood.engine.cube

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.syncloud.mood.engine.deezer.DeezerMatch
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.ReleaseYear
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.musicbrainz.Recording
import org.syncloud.mood.engine.store.SongMetaTable
import org.syncloud.mood.engine.time.Instants
import java.time.Instant

class Enricher(
    private val deezer: DeezerApi,
    private val musicBrainz: MusicBrainzApi,
    private val meta: SongMetaTable,
    private val now: () -> Instant,
    private val log: EngineLog,
) {

    fun due(songs: List<SongRef>, known: Map<String, SongMeta>, limit: Int): List<SongRef> {
        val current = now()
        val seen = HashSet<String>(songs.size)
        val due = mutableListOf<SongRef>()
        val priority = HashMap<String, Int>()
        for (s in songs) {
            if (s.uri.isEmpty() || !seen.add(s.uri)) continue
            val m = known[s.uri]
            priority[s.uri] = when {
                m == null -> UNCHECKED
                m.deezerId == 0L && Instants.saturatedNanos(m.checkedAt, current) >= MISSING_RETRY_NANOS -> MISSING
                m.deezerId != 0L && Instants.saturatedNanos(m.checkedAt, current) >= REFRESH_AFTER_NANOS -> STALE
                else -> continue
            }
            due += s
        }
        return due.sortedWith { a, b -> priority.getValue(a.uri).compareTo(priority.getValue(b.uri)) }.take(minOf(due.size, limit))
    }

    suspend fun enrich(songs: List<SongRef>, known: MutableMap<String, SongMeta>, limit: Int): EnrichOutcome {
        var done = 0
        var streak = 0
        for (song in due(songs, known, limit)) {
            currentCoroutineContext().ensureActive()
            val found = try {
                lookup(song)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                streak++
                log.debug("deezer metadata lookup failed", "song", song.name, "artist", song.artist, "error", e)
                if (streak >= MAX_FAILURE_STREAK) {
                    return EnrichOutcome(done, IllegalStateException("deezer metadata: $streak lookups failed in a row: ${Failures.message(e)}", e))
                }
                continue
            }
            streak = 0
            try {
                meta.put(found)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return EnrichOutcome(done, e)
            }
            known[found.uri] = found
            done++
        }
        return EnrichOutcome(done, null)
    }

    private suspend fun lookup(song: SongRef): SongMeta {
        val checkedAt = now()
        val artist = song.artist.substringBefore(", ")
        val versions = mutableListOf<Track>()
        var isrcYear = 0
        if (song.isrc.isNotEmpty()) {
            val t = deezer.trackByIsrc(song.isrc)
            if (t != null && t.id != 0L) {
                versions += t
                isrcYear = ReleaseYear.of(t.released())
            }
        }
        val tracks = deezer.searchTrack(artist, song.name, SEARCH_CANDIDATES)
        versions += DeezerMatch.versions(tracks, artist, song.name)
        if (versions.isEmpty()) {
            val best = DeezerMatch.bestTrack(tracks, artist, song.name)
            if (best != null && best.id != 0L) versions += best
        }
        var deezerId = 0L
        var rank = 0
        var popularYear = 0
        if (versions.isNotEmpty()) {
            val popular = versions.maxWith { a, b -> a.rank.compareTo(b.rank) }
            deezerId = popular.id
            rank = popular.rank
            popularYear = ReleaseYear.of(popular.released())
            if (popularYear == 0) {
                val full = deezer.track(popular.id)
                popularYear = ReleaseYear.of(full.released())
                rank = maxOf(rank, full.rank)
            }
        }
        val originalYear = originalYear(song, artist)
        return SongMeta(uri = song.uri, deezerId = deezerId, rank = rank, year = Years.earliest(isrcYear, popularYear, originalYear), checkedAt = checkedAt)
    }

    private suspend fun originalYear(song: SongRef, artist: String): Int {
        var byIsrc = emptyList<Recording>()
        if (song.isrc.isNotEmpty()) byIsrc = musicBrainz.recordingsByIsrc(song.isrc)
        val found = musicBrainz.searchRecordings(artist, song.name)
        return OriginalYear.of(byIsrc, found, artist, song.name)
    }

    private companion object {
        const val DAY_NANOS = 24L * 3600 * 1_000_000_000L
        const val MISSING_RETRY_NANOS = 14 * DAY_NANOS
        const val REFRESH_AFTER_NANOS = 60 * DAY_NANOS
        const val MAX_FAILURE_STREAK = 5
        const val SEARCH_CANDIDATES = 10
        const val UNCHECKED = 0
        const val MISSING = 1
        const val STALE = 2
    }
}
