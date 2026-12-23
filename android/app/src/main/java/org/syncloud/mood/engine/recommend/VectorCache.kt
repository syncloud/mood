package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import org.syncloud.mood.engine.analysis.EmbedException
import org.syncloud.mood.engine.deezer.DeezerMatch
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.store.VectorsTable
import java.time.Duration
import java.time.Instant

class VectorCache(
    private val vectors: VectorsTable,
    private val deezer: DeezerApi,
    private val embedder: EmbedderApi,
    private val now: () -> Instant,
    private val log: EngineLog,
) {

    suspend fun cached(key: String): FloatArray? =
        try {
            vectors.get(key)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("vector cache read failed", "key", key, "error", e)
            null
        }

    suspend fun forSeed(seed: Seed): FloatArray? {
        cached(seed.uri)?.let { return it }
        if (failedRecently(seed.uri)) return null
        val track = findDeezer(seed)
        if (track == null) {
            markFailed(seed.uri, "no deezer match")
            return null
        }
        return embed(seed.uri, seed.artist, seed.name, track)
    }

    suspend fun forDeezer(track: Track): FloatArray? {
        val key = VectorKeys.deezer(track.id)
        cached(key)?.let { return it }
        if (failedRecently(key)) return null
        return embed(key, track.artist.name, track.title, track)
    }

    private suspend fun findDeezer(seed: Seed): Track? {
        if (seed.isrc.isNotEmpty()) {
            deezer.trackByIsrc(seed.isrc)?.let { return it }
        }
        val tracks = deezer.searchTrack(seed.artist, seed.name, 5)
        return DeezerMatch.bestTrack(tracks, seed.artist, seed.name)
    }

    private suspend fun embed(key: String, artist: String, title: String, original: Track): FloatArray? {
        val track = withPreview(original, artist, title)
        if (track.preview.isEmpty()) {
            markFailed(key, "no preview")
            return null
        }
        val embedding = try {
            embedder.embed(track.preview)
        } catch (e: EmbedException) {
            if (!e.permanent) throw e
            markFailed(key, e.detail)
            return null
        }
        vectors.put(key, embedding.model, embedding.vector, now())
        if (track.id != 0L && key != VectorKeys.deezer(track.id)) {
            vectors.put(VectorKeys.deezer(track.id), embedding.model, embedding.vector, now())
        }
        return embedding.vector
    }

    private suspend fun withPreview(original: Track, artist: String, title: String): Track {
        var track = original
        if (track.preview.isEmpty() && track.id != 0L) {
            val fresh = deezer.track(track.id)
            track = track.copy(preview = fresh.preview)
        }
        if (track.preview.isNotEmpty() || artist.isEmpty() || title.isEmpty()) return track
        val tracks = deezer.searchTrack(artist, title, PREVIEW_SEARCH_LIMIT)
        val playable = tracks.filter { it.preview.isNotEmpty() }
        val other = DeezerMatch.bestTrack(playable, artist, title) ?: return track
        log.debug("analysing another deezer version with a preview", "artist", artist, "title", title, "from", track.id, "to", other.id)
        return other
    }

    private suspend fun failedRecently(key: String): Boolean =
        try {
            vectors.failedSince(key, now().minus(FAILURE_RETRY))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("vector failure lookup failed, analysing again", "key", key, "error", e)
            false
        }

    private suspend fun markFailed(key: String, reason: String) {
        try {
            vectors.markFailed(key, reason, now())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("cannot record vector failure", "key", key, "error", e)
        }
    }

    private companion object {
        val FAILURE_RETRY: Duration = Duration.ofDays(14)
        const val PREVIEW_SEARCH_LIMIT = 10
    }
}
