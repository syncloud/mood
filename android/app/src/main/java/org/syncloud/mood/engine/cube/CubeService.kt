package org.syncloud.mood.engine.cube

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.model.NotFoundException
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.random.Pcg
import org.syncloud.mood.engine.recommend.Taste
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.time.Instants
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class CubeService(
    private val db: Database,
    private val indexer: Indexer,
    private val enricher: Enricher,
    private val spotify: SpotifyApi,
    private val playlist: PlaylistApi,
    private val now: () -> Instant,
    private val log: EngineLog,
    private val zone: ZoneId,
) {

    private val snapshotLock = Mutex()
    private var cached: Snapshot? = null
    private var cachedAt: Instant = Instants.ZERO
    private val warmer = Mutex()
    private val warmingState = MutableStateFlow(false)

    val warming: StateFlow<Boolean> = warmingState.asStateFlow()

    suspend fun invalidate() {
        snapshotLock.withLock { cached = null }
    }

    suspend fun warm() {
        if (!warmer.tryLock()) return
        try {
            doWarm()
        } finally {
            warmer.unlock()
        }
    }

    suspend fun warmWait() {
        warmer.withLock { doWarm() }
    }

    private suspend fun doWarm() {
        warmingState.value = true
        try {
            val library = db.library.all()
            val pool = db.pool.all()
            val features = db.features.all()
            indexer.index(FeatureKeys.of(library, pool), features)
            resetOutdatedMeta()
            val known = db.songMeta.all()
            val enriched = enricher.enrich(SongRefs.of(library, pool), known, ENRICH_LIMIT)
            if (enriched.done > 0) log.info("song metadata updated", "count", enriched.done)
            invalidate()
            snapshot()
            enriched.error?.let { throw it }
        } finally {
            warmingState.value = false
        }
    }

    private suspend fun resetOutdatedMeta() {
        val version = db.settings.get(SettingKeys.SONG_META_VERSION)
        if (version == SONG_META_VERSION) return
        db.songMeta.clear()
        log.info("song metadata format changed, fetching it again", "from", version, "to", SONG_META_VERSION)
        db.settings.set(SettingKeys.SONG_META_VERSION, SONG_META_VERSION)
    }

    suspend fun play(axes: List<Axis>): PlayResult {
        val picks = choose(axes)
        val uris = picks.map { it.point.uri }
        val started = start(uris)
        val playlistUri = try {
            playlist.write(uris)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!started) throw Failures.wrap("write playlist", e)
            log.warn("now playlist not updated, playback already started", "error", e)
            ""
        }
        val tally = Satisfy.tally(picks)
        return PlayResult(picks, playlistUri, started, tally.exact, tally.relaxed)
    }

    suspend fun snapshot(): Snapshot = snapshotLock.withLock {
        val current = cached
        if (current != null && Instants.saturatedNanos(cachedAt, now()) < SNAPSHOT_TTL.toNanos()) return@withLock current
        val built = build()
        cached = built
        cachedAt = now()
        built
    }

    private suspend fun choose(axes: List<Axis>): List<Pick> {
        val snap = snapshot()
        val blocked = blocked()
        val picks = Selection.select(snap.points, axes, blocked, NOW_SIZE, PER_ARTIST)
        if (picks.isEmpty()) throw NotFoundException("no songs near this spot yet")
        return picks
    }

    private suspend fun start(uris: List<String>): Boolean {
        val devices = try {
            spotify.devices()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("cannot list spotify devices", "error", e)
            return false
        }
        val device = DeviceChoice.choose(devices)
        if (device == null) {
            log.info("no spotify device available, leaving playback to the app", "devices", devices.size)
            return false
        }
        try {
            spotify.playTracks(device.id, uris)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("cannot start playback, leaving it to the app", "device", device.name, "type", device.type, "error", e)
            return false
        }
        log.info("cube playback started", "device", device.name, "type", device.type, "tracks", uris.size)
        return true
    }

    private suspend fun blocked(): Set<String> {
        val events = db.events.all()
        val since = now().minus(RECENT_BLOCK)
        val blocked = HashSet<String>()
        for (ev in events) {
            val recentPlay = (ev.kind == EventKinds.PLAY || ev.kind == EventKinds.COMPLETE || ev.kind == EventKinds.SKIP) && !ev.at.isBefore(since)
            if (ev.kind == EventKinds.DISLIKE || (ev.kind == EventKinds.SKIP && ev.positionMs < Novelty.EARLY_SKIP_MS) || recentPlay) {
                blocked += ev.uri
            }
        }
        val history = try {
            spotify.recentlyPlayed()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("recently played unavailable", "error", e)
            emptyList()
        }
        for (h in history) {
            if (!h.playedAt.isBefore(since)) blocked += h.track.uri
        }
        return blocked
    }

    private suspend fun build(): Snapshot {
        val library = db.library.all()
        val pool = db.pool.all()
        val events = db.events.all()
        val features = db.features.all()
        try {
            val n = indexer.index(FeatureKeys.of(library, pool), features)
            if (n > 0) log.info("cube features computed", "count", n)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("cube features incomplete", "error", e)
        }
        val meta = db.songMeta.all()
        val disliked = LinkedHashSet<String>()
        for (ev in events) {
            if (ev.kind == EventKinds.DISLIKE) disliked += ev.uri
        }
        val novelty = Novelty(library, events)
        val points = mutableListOf<Point>()
        val raws = mutableListOf<Map<String, Double>>()
        fun add(base: Point, via: String, spotifyYear: Int): Boolean {
            if (base.uri in disliked) return false
            val n = novelty.of(base.uri, base.artist, via) ?: return false
            return accept(base, n, spotifyYear, features, meta, points, raws)
        }
        val libraryTracks = HashSet<String>(library.size)
        val seen = HashSet<String>(library.size + pool.size)
        for (t in library) {
            libraryTracks += Keys.track(t.artist, t.name)
            val base = Point(uri = t.uri, name = t.name, artist = t.artist, isrc = t.isrc, vectorKey = t.uri, library = true)
            if (add(base, "", t.releaseYear)) seen += t.uri
        }
        for (t in pool) {
            if (t.uri in seen || Keys.track(t.artist, t.name) in libraryTracks) continue
            val base = Point(uri = t.uri, name = t.name, artist = t.artist, album = t.album, imageUrl = t.imageUrl, isrc = t.isrc, vectorKey = t.vectorKey)
            if (add(base, t.via, t.releaseYear)) seen += t.uri
        }
        val year = now().atZone(zone).year
        val normalized = Normalization.normalize(raws, year)
        for (i in points.indices) points[i] = points[i].copy(values = normalized[i], modern = Normalization.modern(points[i].year, year))
        scoreTaste(points, disliked)
        return Snapshot(points)
    }

    private fun accept(
        candidate: Point,
        novelty: Double,
        spotifyYear: Int,
        features: Map<String, Features>,
        meta: Map<String, SongMeta>,
        points: MutableList<Point>,
        raws: MutableList<Map<String, Double>>,
    ): Boolean {
        var base = candidate
        val raw = HashMap<String, Double>()
        raw[AxisKeys.NOVELTY] = novelty
        val f = features[base.vectorKey]
        if (f != null) {
            raw.putAll(Derive.rawValues(f))
            base = base.copy(heads = true, acoustic = f.acoustic, electronic = f.electronic)
        }
        var year = spotifyYear
        val m = meta[base.uri]
        if (m != null) {
            if (m.deezerId != 0L && m.rank > 0) raw[AxisKeys.OBSCURITY] = m.rank.toDouble()
            year = Years.earliest(m.year, spotifyYear)
        }
        if (year > 0) {
            raw[AxisKeys.ERA] = year.toDouble()
            base = base.copy(year = year)
        }
        points += base.copy(artistKey = Keys.artist(base.artist), trackKey = Keys.track(base.artist, base.name))
        raws += raw
        return true
    }

    private suspend fun scoreTaste(points: MutableList<Point>, disliked: Set<String>) {
        val vectors = arrayOfNulls<FloatArray>(points.size)
        val positives = mutableListOf<FloatArray>()
        for ((i, p) in points.withIndex()) {
            val v = db.vectors.get(p.vectorKey) ?: continue
            vectors[i] = v
            if (p.library) positives += v
        }
        val negatives = mutableListOf<FloatArray>()
        for (uri in disliked) {
            db.vectors.get(uri)?.let { negatives += it }
        }
        val taste = Taste.build(positives, negatives, Pcg(1uL, 2uL))
        if (taste.empty()) return
        for (i in points.indices) {
            val v = vectors[i] ?: continue
            points[i] = points[i].copy(audio = taste.audio(v))
        }
    }

    companion object {
        const val NOW_SIZE = 30
        const val PER_ARTIST = 2
        private val RECENT_BLOCK: Duration = Duration.ofHours(24)
        private val SNAPSHOT_TTL: Duration = Duration.ofMinutes(2)
        private const val ENRICH_LIMIT = 600
        private const val SONG_META_VERSION = "3"
    }
}
