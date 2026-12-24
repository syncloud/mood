package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.textkey.TextKey

class CandidateSource(
    private val listenBrainz: ListenBrainzApi,
    private val deezer: DeezerApi,
    private val mbids: MbidResolver,
    private val log: EngineLog,
) {

    private val lock = Any()
    private val artistMbids = HashMap<String, String>()

    suspend fun collect(seeds: List<Seed>, artists: List<ArtistRef>, set: CandidateSet, perSeed: Int, perArtist: Int) {
        for (seed in seeds) {
            if (!currentCoroutineContext().isActive) return
            fromListenBrainzTrack(seed, set, perSeed)
        }
        for (artist in artists) {
            if (!currentCoroutineContext().isActive) return
            val mbid = artistMbid(artist)
            if (mbid.isNotEmpty()) fromListenBrainzArtist(artist, mbid, set, perArtist)
            fromDeezerArtist(artist, set, perArtist)
        }
    }

    private suspend fun fromListenBrainzTrack(seed: Seed, set: CandidateSet, limit: Int) {
        if (seed.isrc.isEmpty()) return
        val entry = try {
            mbids.recording(seed.isrc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("musicbrainz isrc lookup failed", "isrc", seed.isrc, "error", e)
            return
        }
        if (entry.artistMbid.isNotEmpty()) rememberArtist(seed.artist, entry.artistMbid)
        if (entry.recordingMbid.isEmpty()) return
        val similar = try {
            listenBrainz.similarRecordings(entry.recordingMbid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("listenbrainz similar recordings failed", "mbid", entry.recordingMbid, "error", e)
            return
        }
        var top = 0.0
        for (r in similar) top = maxOf(top, r.score)
        for (r in similar.take(minOf(similar.size, limit))) {
            set.add(r.artistCreditName, r.recordingName, r.recordingMbid, Via.LISTENBRAINZ, seed.label(), seed.weight * RelativeScore.of(r.score, top))
        }
    }

    private suspend fun fromListenBrainzArtist(artist: ArtistRef, mbid: String, set: CandidateSet, limit: Int) {
        val similar = try {
            listenBrainz.similarArtists(mbid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("listenbrainz similar artists failed", "artist", artist.name, "error", e)
            return
        }
        var top = 0.0
        for (a in similar) top = maxOf(top, a.score)
        for (a in similar.take(minOf(similar.size, limit))) {
            val weight = 0.5 * artist.weight * RelativeScore.of(a.score, top)
            deezerTopTracks(a.name, Via.LISTENBRAINZ_ARTIST, artist.name, weight, set)
        }
    }

    private suspend fun fromDeezerArtist(artist: ArtistRef, set: CandidateSet, limit: Int) {
        val found = try {
            deezer.searchArtist(artist.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("deezer artist search failed", "artist", artist.name, "error", e)
            return
        } ?: return
        val related = try {
            deezer.relatedArtists(found.id, limit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("deezer related artists failed", "artist", artist.name, "error", e)
            return
        }
        for ((i, rel) in related.withIndex()) {
            val weight = 0.4 * artist.weight * (1 - i.toDouble() / (related.size + 1).toDouble())
            val tracks = try {
                deezer.topTracks(rel.id, ARTIST_TOP_TRACKS)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.warn("deezer top tracks failed", "artist", rel.name, "error", e)
                continue
            }
            for (t in tracks) set.addDeezer(t, Via.DEEZER_ARTIST, artist.name, weight)
        }
    }

    private suspend fun deezerTopTracks(name: String, via: String, label: String, weight: Double, set: CandidateSet) {
        try {
            val found = deezer.searchArtist(name) ?: return
            val tracks = deezer.topTracks(found.id, ARTIST_TOP_TRACKS)
            for (t in tracks) set.addDeezer(t, via, label, weight)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("deezer top tracks of a similar artist failed", "artist", name, "error", e)
        }
    }

    private suspend fun artistMbid(artist: ArtistRef): String {
        if (artist.mbid.isNotEmpty()) return artist.mbid
        val known = synchronized(lock) { artistMbids[TextKey.artist(artist.name)] }.orEmpty()
        if (known.isNotEmpty()) return known
        val entry = try {
            mbids.artist(artist.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("musicbrainz artist search failed", "artist", artist.name, "error", e)
            return ""
        }
        if (entry.artistMbid.isNotEmpty()) rememberArtist(artist.name, entry.artistMbid)
        return entry.artistMbid
    }

    private fun rememberArtist(name: String, mbid: String) {
        synchronized(lock) { artistMbids[TextKey.artist(name)] = mbid }
    }

    private companion object {
        const val ARTIST_TOP_TRACKS = 3
    }
}
