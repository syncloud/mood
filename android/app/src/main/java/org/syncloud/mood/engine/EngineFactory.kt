package org.syncloud.mood.engine

import androidx.sqlite.SQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.syncloud.mood.engine.analysis.Analyzer
import org.syncloud.mood.engine.analysis.Embedder
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.engine.cube.CubeService
import org.syncloud.mood.engine.cube.CubeWarmup
import org.syncloud.mood.engine.cube.Enricher
import org.syncloud.mood.engine.cube.Indexer
import org.syncloud.mood.engine.deezer.DeezerClient
import org.syncloud.mood.engine.listenbrainz.ListenBrainzClient
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.musicbrainz.MusicBrainzClient
import org.syncloud.mood.engine.random.SecureRandomBytes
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
import org.syncloud.mood.engine.spotify.Pkce
import org.syncloud.mood.engine.spotify.SpotifyClient
import org.syncloud.mood.engine.spotify.SpotifyOAuth
import org.syncloud.mood.engine.spotify.TokenSource
import org.syncloud.mood.engine.storage.Housekeeping
import org.syncloud.mood.engine.storage.StorageMeter
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.textkey.Whitespace
import org.syncloud.mood.engine.throttle.Throttle
import java.io.File
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.time.toJavaDuration

class EngineFactory(
    private val config: Config,
    private val driver: SQLiteDriver,
    private val analyzer: Analyzer,
    private val log: EngineLog,
    private val now: () -> Instant,
) {

    suspend fun open(dataDir: File): Database {
        require(dataDir.path.isNotEmpty()) { "a data directory is required" }
        return withContext(Dispatchers.IO) {
            if (!dataDir.isDirectory && !dataDir.mkdirs()) throw IllegalStateException("data dir: cannot create ${dataDir.path}")
            Database.open(driver, File(dataDir, DATABASE_FILE).path, Dispatchers.IO, Embedder.DIMENSIONS)
        }
    }

    suspend fun create(db: Database, scope: CoroutineScope, clientId: String): MoodEngine {
        val timeout = config.httpTimeout.toJavaDuration()
        val http = OkHttpClient.Builder()
            .connectTimeout(timeout)
            .readTimeout(timeout)
            .writeTimeout(timeout)
            .callTimeout(timeout)
            .build()
        val random = SecureRandomBytes(SecureRandom())
        val oauth = SpotifyOAuth(Whitespace.trim(clientId), config.spotifyRedirectUri, config.spotifyAuthorizeUrl, config.spotifyTokenUrl, http)
        val tokens = TokenSource(oauth, db.tokens, now, log)
        val spotify = SpotifyClient(config.spotifyApiUrl, http, tokens)
        val deezer = DeezerClient(config.deezerUrl, http, Throttle(config.deezerInterval, System::nanoTime))
        val musicBrainz = MusicBrainzClient(config.musicBrainzUrl, config.userAgent, http, Throttle(config.musicBrainzInterval, System::nanoTime))
        val listenBrainz = ListenBrainzClient(config.listenBrainzUrl, config.userAgent, http, Throttle(config.listenBrainzInterval, System::nanoTime))
        val embedder = Embedder(analyzer, http, config.analysisWorkers, Dispatchers.Default)
        val cube = CubeService(
            db = db,
            indexer = Indexer(db.vectors, db.features, embedder, now),
            enricher = Enricher(deezer, musicBrainz, db.songMeta, now, log),
            spotify = spotify,
            playlist = PlaylistWriter(
                spotify,
                db.settings,
                PlaylistTarget(config.nowPlaylistName, PlaylistWriter.NOW_DESCRIPTION, SettingKeys.NOW_ID, SettingKeys.NOW_URI),
                log,
            ),
            now = now,
            log = log,
            zone = ZoneId.systemDefault(),
        )
        val options = Options(
            playlistName = config.playlistName,
            playlistSize = config.playlistSize,
            libraryLimit = config.libraryLimit,
            seedEmbedLimit = config.seedEmbedLimit,
            candidateEmbedLimit = config.candidateEmbedLimit,
            poolSize = config.poolSize,
            analysisWorkers = config.analysisWorkers,
        )
        val warmup = CubeWarmup(cube, scope, log)
        val meter = StorageMeter(db)
        val recommender = Recommender(
            db = db,
            sync = LibrarySync(spotify, db.library, options.libraryLimit, now, log),
            vectors = VectorCache(db.vectors, deezer, embedder, now, log),
            source = CandidateSource(listenBrainz, deezer, MbidResolver(musicBrainz, db.mbids, now, log), log),
            deezerResolver = DeezerResolver(deezer),
            spotifyResolver = SpotifyResolver(spotify, listenBrainz, log),
            playlist = PlaylistWriter(
                spotify,
                db.settings,
                PlaylistTarget(options.playlistName, PlaylistWriter.DISCOVER_DESCRIPTION, SettingKeys.PLAYLIST_ID, SettingKeys.PLAYLIST_URI),
                log,
            ),
            housekeeping = Housekeeping(db, options, meter, { file -> file.usableSpace }, log),
            progress = Progress(),
            options = options,
            scope = scope,
            now = now,
            log = log,
            afterRun = warmup::start,
        )
        val engine = MoodEngine(
            settings = db.settings,
            events = db.events,
            recommendations = db.recommendations,
            oauth = oauth,
            tokens = tokens,
            states = AuthStates(LOGIN_TTL, now, random),
            pkce = Pkce(random),
            recommender = recommender,
            cube = cube,
            meter = meter,
            scope = scope,
            requestTimeout = config.requestTimeout,
            now = now,
            log = log,
        )
        engine.start(clientId)
        return engine
    }

    private companion object {
        const val DATABASE_FILE = "mood.db"
        val LOGIN_TTL: Duration = Duration.ofMinutes(15)
    }
}
