package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.Recommendation
import org.syncloud.mood.engine.random.Pcg
import org.syncloud.mood.engine.storage.Housekeeping
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.time.Instants
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

class Recommender(
    private val db: Database,
    private val sync: LibrarySync,
    private val vectors: VectorCache,
    private val source: CandidateSource,
    private val deezerResolver: DeezerResolver,
    private val spotifyResolver: SpotifyResolver,
    private val playlist: PlaylistWriter,
    private val housekeeping: Housekeeping,
    private val progress: Progress,
    private val options: Options,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val log: EngineLog,
    private val afterRun: () -> Unit,
) {

    private val lock = Any()
    private var current: Flight? = null
    private val runningState = MutableStateFlow(false)
    private val lastErrorState = MutableStateFlow("")
    private val completedState = MutableStateFlow(false)

    val running: StateFlow<Boolean> = runningState.asStateFlow()
    val lastError: StateFlow<String> = lastErrorState.asStateFlow()
    val completed: StateFlow<Boolean> = completedState.asStateFlow()
    val activity: StateFlow<Activity> = progress.state

    fun rememberLastError(message: String) {
        lastErrorState.value = message
    }

    fun rememberCompleted(done: Boolean) {
        completedState.update { it || done }
    }

    fun isRunning(): Boolean = synchronized(lock) { current != null }

    fun start(): Boolean = claim().fresh

    suspend fun runOrWait() {
        claim().flight.done.await()
    }

    private fun claim(): Claim {
        val claim = synchronized(lock) {
            val running = current
            if (running != null) return Claim(running, false)
            val flight = Flight()
            current = flight
            runningState.value = true
            Claim(flight, true)
        }
        val flight = claim.flight
        scope.launch(start = CoroutineStart.ATOMIC) {
            var failure: Throwable? = null
            try {
                execute()
            } catch (e: Throwable) {
                failure = e
            } finally {
                finish(flight, failure)
            }
        }
        return claim
    }

    private fun finish(flight: Flight, failure: Throwable?) {
        synchronized(lock) {
            current = null
            runningState.value = false
        }
        if (failure == null) flight.done.complete(Unit) else flight.done.completeExceptionally(failure)
    }

    private suspend fun execute() {
        try {
            val started = now()
            log.info("recommendation run started")
            val failure = try {
                recommend()
                null
            } catch (e: Throwable) {
                e
            }
            val seconds = Instants.saturatedNanos(started, now()) / 1_000_000_000L
            when (failure) {
                null -> log.info("recommendation run finished", "duration", seconds)
                is CancellationException -> log.info("recommendation run cancelled", "duration", seconds)
                else -> log.error("recommendation run failed", "error", failure, "duration", seconds)
            }
            if (failure !is CancellationException) record(failure?.let { Failures.message(it) }.orEmpty())
            if (failure != null) throw failure
            completedState.value = true
            afterRun()
        } finally {
            progress.begin(Phase.IDLE, 0)
        }
    }

    private suspend fun record(message: String) {
        withContext(NonCancellable) {
            try {
                db.settings.set(SettingKeys.LAST_ERROR, message)
                lastErrorState.value = message
            } catch (e: Exception) {
                log.error("cannot record run result", "error", e)
            }
        }
    }

    private suspend fun recommend() {
        val rng = newRand()
        val at = now()
        val runId = Instants.rfc3339Nano(at)
        progress.begin(Phase.LIBRARY, 0)
        val profile = try {
            sync.sync()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw Failures.wrap("read spotify library", e)
        }
        val events = db.events.all()
        val split = Signals.apply(profile.seeds, events)
        val exclusions = exclusions(profile.library, events)
        for (t in profile.recent) exclusions.addTrack(t.uri, t.externalIds.isrc, t.firstArtist(), t.name)
        val taste = buildTaste(split.positives, split.negatives, rng)
        log.info("taste profile", "seeds", split.positives.size, "negatives", split.negatives.size, "clusters", taste.positives.size)
        val seeds = Sampling.weighted(split.positives, { it.weight }, options.seedSample, rng)
        val artists = Sampling.weighted(ArtistMerge.of(profile.artists, seeds), { it.weight }, options.artistSample, rng)
        val set = CandidateSet()
        progress.begin(Phase.CANDIDATES, 0)
        source.collect(seeds, artists, set, options.perSeed, options.perArtist)
        currentCoroutineContext().ensureActive()
        log.info("candidates collected", "count", set.size(), "seeds", seeds.size, "artists", artists.size)
        val scored = evaluate(set.ranked(), exclusions, options.candidateEmbedLimit) { TasteScore.of(it, taste) }
        progress.begin(Phase.POOL, 0)
        val finalized = finalize(scored, exclusions, runId, options.playlistSize, 2)
        val error = finalized.error
        if (error != null && finalized.recommendations.isEmpty()) throw error
        if (finalized.recommendations.isEmpty()) throw IllegalStateException("no recommendations found")
        val uris = finalized.recommendations.map { it.uri }
        try {
            playlist.write(uris)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw Failures.wrap("write playlist", e)
        }
        db.recommendations.save(finalized.recommendations)
        val pool = finalized.pool + extendPool(scored, exclusions, finalized.pool, options.poolSize - finalized.pool.size)
        db.pool.upsert(pool, at)
        log.info("pool updated", "added", pool.size)
        try {
            housekeeping.clean(at, runId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw Failures.wrap("clean up storage", e)
        }
    }

    private suspend fun extendPool(scored: List<Candidate>, exclusions: Exclusions, taken: List<PoolTrack>, limit: Int): List<PoolTrack> {
        if (limit <= 0) return emptyList()
        val queue = mutableListOf<Candidate>()
        for (c in scored) {
            if (queue.size >= limit) break
            if (c.spotifyTried || c.vector == null || c.vectorKey().isEmpty()) continue
            queue += c
        }
        val results = arrayOfNulls<PoolTrack>(queue.size)
        Parallel.forEach(queue.size, RESOLVE_WORKERS) { i ->
            val c = queue[i]
            val t = try {
                spotifyResolver.resolveCheap(c)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.debug("pool resolution failed", "artist", c.artist, "title", c.title, "error", e)
                return@forEach
            }
            if (t == null || !exclusions.allowsTrack(t)) return@forEach
            results[i] = PoolTracks.of(t, c, t.externalIds.isrc)
        }
        val seen = HashSet<String>(taken.size)
        for (t in taken) seen += t.uri
        val out = mutableListOf<PoolTrack>()
        for (result in results) {
            if (result == null || result.uri in seen) continue
            seen += result.uri
            out += result
        }
        return out
    }

    private suspend fun buildTaste(positives: List<Seed>, negatives: List<Seed>, rng: Pcg): Taste {
        val positiveVectors = mutableListOf<FloatArray>()
        val missing = mutableListOf<Seed>()
        for (s in positives) {
            val v = vectors.cached(s.uri)
            if (v != null) positiveVectors += v else missing += s
        }
        val limited = missing.take(minOf(missing.size, options.seedEmbedLimit))
        progress.begin(Phase.TASTE, limited.size + negatives.size)
        val embedded = embedSeeds(limited)
        positiveVectors += embedded.first
        val negativeEmbedded = embedSeeds(negatives)
        val transient = embedded.second + negativeEmbedded.second
        currentCoroutineContext().ensureActive()
        if (transient > 0) log.warn("some seeds could not be embedded this run", "count", transient)
        return Taste.build(positiveVectors, negativeEmbedded.first, rng)
    }

    private suspend fun embedSeeds(seeds: List<Seed>): Pair<List<FloatArray>, Int> {
        val results = arrayOfNulls<FloatArray>(seeds.size)
        val transient = AtomicInteger()
        Parallel.forEach(seeds.size, feeders()) { i ->
            try {
                results[i] = vectors.forSeed(seeds[i])
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                transient.incrementAndGet()
                log.debug("seed embedding failed", "seed", seeds[i].label(), "error", e)
            } finally {
                progress.step()
            }
        }
        return Pair(results.filterNotNull(), transient.get())
    }

    private suspend fun evaluate(ranked: List<Candidate>, exclusions: Exclusions, limit: Int, score: (Candidate) -> Double?): List<Candidate> {
        val pool = ArrayList<Candidate>(minOf(limit, ranked.size))
        for (c in ranked) {
            if (pool.size >= limit) break
            if (exclusions.allows(c)) pool += c
        }
        val guard = Any()
        progress.begin(Phase.ANALYSIS, pool.size)
        Parallel.forEach(pool.size, feeders()) { i ->
            try {
                val c = pool[i]
                try {
                    deezerResolver.resolve(c)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    log.debug("deezer resolution failed", "artist", c.artist, "title", c.title, "error", e)
                }
                if (!c.hasDeezer) return@forEach
                if (!exclusions.allows(c)) {
                    c.excluded = true
                    return@forEach
                }
                val v = try {
                    vectors.forDeezer(c.deezer)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    log.debug("candidate embedding failed", "artist", c.artist, "title", c.title, "error", e)
                    null
                }
                val popularity = Popularity.of(c)
                synchronized(guard) {
                    c.vector = v
                    c.popularity = popularity
                }
            } finally {
                progress.step()
            }
        }
        val scored = ArrayList<Candidate>(pool.size)
        for (c in pool) {
            if (c.excluded) continue
            val s = score(c) ?: continue
            c.score = s
            scored += c
        }
        return scored.sortedWith { a, b -> Weights.compareDescending(a.score, b.score) }
    }

    private suspend fun finalize(scored: List<Candidate>, exclusions: Exclusions, runId: String, size: Int, perArtist: Int): Finalized {
        val at = now()
        val seen = HashSet<String>()
        val recs = mutableListOf<Recommendation>()
        val pool = mutableListOf<PoolTrack>()
        for (c in Diversity.limitPerArtist(scored, perArtist)) {
            if (recs.size >= size) break
            c.spotifyTried = true
            val t = try {
                spotifyResolver.resolve(c)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (SpotifyFailure.fatal(e)) return Finalized(recs, pool, e)
                log.warn("spotify resolution failed", "artist", c.artist, "title", c.title, "error", e)
                continue
            }
            if (t == null || t.uri in seen || !exclusions.allowsTrack(t)) continue
            seen += t.uri
            val isrc = t.externalIds.isrc.ifEmpty { c.isrc() }
            recs += Recommendation(
                uri = t.uri,
                name = t.name,
                artist = ArtistNames.of(t),
                album = t.album.name,
                imageUrl = t.imageUrl(),
                isrc = isrc,
                score = c.score,
                reason = Reason.of(c),
                runId = runId,
                position = recs.size,
                createdAt = at,
            )
            if (c.vectorKey().isNotEmpty() && c.vector != null) pool += PoolTracks.of(t, c, isrc)
        }
        return Finalized(recs, pool, null)
    }

    private suspend fun exclusions(library: List<LibraryTrack>, events: List<Event>): Exclusions {
        val ex = Exclusions()
        for (t in library) ex.addTrack(t.uri, t.isrc, t.artist, t.name)
        for (ev in events) ex.addTrack(ev.uri, "", ev.artist, ev.name)
        for (r in db.recommendations.all()) ex.addTrack(r.uri, r.isrc, r.artist, r.name)
        return ex
    }

    private fun feeders(): Int = maxOf(1, options.analysisWorkers) * 2

    private fun newRand(): Pcg {
        val at = now()
        val seed = (at.epochSecond * 1_000_000_000L + at.nano).toULong()
        return Pcg(seed, seed xor 0x9e3779b97f4a7c15uL)
    }

    private companion object {
        const val RESOLVE_WORKERS = 4
    }
}
