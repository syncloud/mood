package org.syncloud.mood.engine.golden.world

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.recommend.CandidateSource
import org.syncloud.mood.engine.recommend.DeezerResolver
import org.syncloud.mood.engine.recommend.LibrarySync
import org.syncloud.mood.engine.recommend.MbidResolver
import org.syncloud.mood.engine.recommend.Options
import org.syncloud.mood.engine.recommend.PlaylistTarget
import org.syncloud.mood.engine.recommend.PlaylistWriter
import org.syncloud.mood.engine.recommend.Progress
import org.syncloud.mood.engine.recommend.Recommender
import org.syncloud.mood.engine.recommend.SpotifyResolver
import org.syncloud.mood.engine.recommend.VectorCache
import org.syncloud.mood.engine.storage.Housekeeping
import org.syncloud.mood.engine.storage.StorageMeter
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.time.Instants
import java.io.File
import java.time.Duration
import java.time.Instant

class RunGoldenTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var scope: CoroutineScope

    @Volatile
    private var current: Instant = Instant.EPOCH

    @Before
    fun start() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun stop() {
        scope.cancel()
    }

    @Test
    fun runsPickTheSameSongs() = runBlocking {
        val fixture = WorldFiles.load("run.json", RunFixture.serializer())
        val start = Instants.parse(fixture.now)
        assertEquals(listOf(0L, 26L), fixture.runs.map { it.advanceHours })
        assertTrue(fixture.runs.all { it.recommendations.isNotEmpty() && it.pool.isNotEmpty() && it.vectors.isNotEmpty() })
        assertTrue(fixture.world.previews.all { it.vector.size == WorldFiles.DIMENSION })
        val db = Database.open(BundledSQLiteDriver(), File(folder.root, "mood.db").path, Dispatchers.IO, WorldFiles.DIMENSION)
        try {
            for (kv in fixture.world.settings) db.settings.set(kv.key, kv.value)
            db.events.add(fixture.world.events.map { Event(it.uri, it.name, it.artist, it.kind, it.positionMs, it.durationMs, Instants.parse(it.at)) })
            val spotify = WorldSpotify(fixture.world)
            val deezer = WorldDeezer(fixture.world)
            val musicBrainz = WorldMusicBrainz(fixture.world)
            val listenBrainz = WorldListenBrainz(fixture.world)
            val embedder = WorldEmbedder(fixture.world)
            val now = { current }
            val o = fixture.options
            val options = Options(
                playlistName = o.playlistName,
                playlistSize = o.playlistSize,
                libraryLimit = o.libraryLimit,
                seedEmbedLimit = o.seedEmbedLimit,
                candidateEmbedLimit = o.candidateEmbedLimit,
                seedSample = o.seedSample,
                artistSample = o.artistSample,
                perSeed = o.perSeed,
                perArtist = o.perArtist,
                analysisWorkers = o.analysisWorkers,
                poolSize = o.poolSize,
            )
            val recommender = Recommender(
                db = db,
                sync = LibrarySync(spotify, db.library, options.libraryLimit, now, SilentLog),
                vectors = VectorCache(db.vectors, deezer, embedder, now, SilentLog),
                source = CandidateSource(listenBrainz, deezer, MbidResolver(musicBrainz, db.mbids, now, SilentLog), SilentLog),
                deezerResolver = DeezerResolver(deezer),
                spotifyResolver = SpotifyResolver(spotify, listenBrainz, SilentLog),
                playlist = PlaylistWriter(
                    spotify,
                    db.settings,
                    PlaylistTarget(options.playlistName, PlaylistWriter.DISCOVER_DESCRIPTION, SettingKeys.PLAYLIST_ID, SettingKeys.PLAYLIST_URI),
                    SilentLog,
                ),
                housekeeping = Housekeeping(db, options, StorageMeter(db), { Long.MAX_VALUE }, SilentLog),
                progress = Progress(),
                options = options,
                scope = scope,
                now = now,
                log = SilentLog,
                afterRun = {},
            )
            for ((index, expected) in fixture.runs.withIndex()) {
                val label = "run $index"
                current = start.plus(Duration.ofHours(expected.advanceHours))
                musicBrainz.calls.set(0)
                embedder.calls.set(0)
                val error = try {
                    recommender.runOrWait()
                    ""
                } catch (e: Exception) {
                    Failures.message(e)
                }
                assertEquals("$label error", expected.error, error)
                assertEquals("$label last error", expected.lastError, db.settings.get(SettingKeys.LAST_ERROR))
                val replaced = spotify.replaced()
                assertEquals("$label playlist ids", expected.playlists.map { it.id }, replaced.keys.sorted())
                for (playlist in expected.playlists) assertEquals("$label playlist ${playlist.id}", playlist.uris, replaced.getValue(playlist.id))
                assertEquals("$label created", expected.created, spotify.created())
                val runId = Instants.rfc3339Nano(current)
                WorldAssert.recommendations(label, expected.recommendations, db.recommendations.all()) { row ->
                    if (index > 0 && row.runId == runId) FLOAT16_SCORE_TOLERANCE else WorldAssert.TOLERANCE
                }
                WorldAssert.pool(label, expected.pool, db.pool.all())
                WorldAssert.library(label, expected.library, db.library.all())
                assertEquals("$label vector keys", expected.vectors.map { it.key }, Rows.keys(db, "SELECT key FROM vectors ORDER BY key"))
                for (v in expected.vectors) WorldAssert.storedVector("$label vector ${v.key}", v.vector, db.vectors.get(v.key))
                assertEquals("$label failures", expected.failures, Rows.keys(db, "SELECT key FROM vector_failures ORDER BY key"))
                WorldAssert.mbidRows(label, expected.mbids, Rows.mbids(db))
                assertEquals("$label settings", (expected.settings + STORAGE_SETTINGS).sortedBy { it.key }, Rows.settings(db))
                assertEquals("$label musicbrainz calls", expected.musicbrainzCalls, musicBrainz.calls.get())
                assertEquals("$label embed calls", expected.embedCalls, embedder.calls.get())
            }
        } finally {
            db.close()
        }
    }

    private companion object {
        const val FLOAT16_SCORE_TOLERANCE = 5e-5
        val STORAGE_SETTINGS = listOf(
            KeyValue(SettingKeys.DATABASE_LAYOUT, Housekeeping.LAYOUT),
            KeyValue(SettingKeys.VECTOR_FORMAT, Housekeeping.VECTORS_FLOAT16),
        )
    }
}
