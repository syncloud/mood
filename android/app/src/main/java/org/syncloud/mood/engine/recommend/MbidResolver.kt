package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.MbidEntry
import org.syncloud.mood.engine.textkey.SimpleCase
import org.syncloud.mood.engine.textkey.TextKey
import org.syncloud.mood.engine.time.Instants
import java.time.Instant

class MbidResolver(
    private val musicBrainz: MusicBrainzApi,
    private val cache: MbidCache,
    private val now: () -> Instant,
    private val log: EngineLog,
) {

    suspend fun recording(isrc: String): MbidEntry {
        val key = "isrc:" + SimpleCase.upper(isrc)
        cached(key) { it.recordingMbid.isNotEmpty() }?.let { return it }
        val recordings = musicBrainz.recordingsByIsrc(isrc)
        var entry = MbidEntry(updatedAt = now())
        if (recordings.isNotEmpty()) {
            val artist = recordings[0].firstArtist()
            entry = entry.copy(recordingMbid = recordings[0].id, artistMbid = artist.id, artistName = artist.name)
        }
        cache.put(key, entry)
        return entry
    }

    suspend fun artist(name: String): MbidEntry {
        val key = "artist:" + TextKey.artist(name)
        cached(key) { it.artistMbid.isNotEmpty() }?.let { return it }
        val artist = musicBrainz.searchArtist(name)
        var entry = MbidEntry(updatedAt = now())
        if (artist != null) entry = entry.copy(artistMbid = artist.id, artistName = artist.name)
        cache.put(key, entry)
        return entry
    }

    private suspend fun cached(key: String, found: (MbidEntry) -> Boolean): MbidEntry? {
        val entry = try {
            cache.get(key)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("musicbrainz id cache read failed, asking musicbrainz", "key", key, "error", e)
            null
        } ?: return null
        if (found(entry) || Instants.saturatedNanos(entry.updatedAt, now()) < RETRY_NANOS) return entry
        return null
    }

    private companion object {
        const val RETRY_NANOS = 30L * 24 * 3600 * 1_000_000_000L
    }
}
