package org.syncloud.mood.engine.mood

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.EngineFactory
import org.syncloud.mood.engine.EngineTimeoutException
import org.syncloud.mood.engine.ListenEvent
import org.syncloud.mood.engine.MoodEngine
import org.syncloud.mood.engine.analysis.Embedder
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.engine.cube.Axis
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.InvalidRequestException
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.model.Recommendation
import org.syncloud.mood.engine.random.CountingBytes
import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.engine.spotify.FormFields
import org.syncloud.mood.engine.spotify.Pkce
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import java.io.File
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class MoodEngineTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private val accounts = AccountsDispatcher()
    private val now = Instant.parse("2026-12-17T12:00:00Z")
    private val opened = mutableListOf<OpenEngine>()

    @Before
    fun serve() {
        server.dispatcher = accounts
        server.start()
    }

    @After
    fun stop() = runBlocking {
        opened.forEach { it.close() }
        server.shutdown()
    }

    private fun config(requestTimeout: Duration = 150.seconds): Config = Config(
        spotifyApiUrl = server.url("/v1").toString(),
        spotifyTokenUrl = server.url(AccountsDispatcher.TOKEN_PATH).toString(),
        deezerUrl = server.url("/deezer").toString(),
        musicBrainzUrl = server.url("/musicbrainz").toString(),
        listenBrainzUrl = server.url("/listenbrainz").toString(),
        requestTimeout = requestTimeout,
    )

    private suspend fun start(clientId: String, dir: File = folder.root, config: Config = config()): MoodEngine {
        val factory = EngineFactory(config, BundledSQLiteDriver(), StubAnalyzer(), SilentLog) { now }
        val db = factory.open(dir)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val engine = try {
            factory.create(db, scope, clientId)
        } catch (e: Throwable) {
            scope.cancel()
            db.close()
            throw e
        }
        opened += OpenEngine(engine, db, scope)
        return engine
    }

    private suspend fun close(engine: MoodEngine) {
        val open = opened.first { it.engine === engine }
        opened -= open
        open.close()
    }

    private suspend fun login(engine: MoodEngine) {
        val state = engine.startLogin().toHttpUrl().queryParameter("state")!!
        engine.finishLogin("c", state)
    }

    private suspend fun <T> database(block: suspend (Database) -> T): T {
        val db = Database.open(BundledSQLiteDriver(), File(folder.root, "mood.db").path, Dispatchers.IO, Embedder.DIMENSIONS)
        try {
            return block(db)
        } finally {
            db.close()
        }
    }

    @Test
    fun startOpensTheDatabaseAndReportsAnIdleDisconnectedStatus() = runBlocking {
        val engine = start("")

        assertTrue(File(folder.root, "mood.db").isFile)
        val status = engine.status()
        assertFalse(status.spotifyConnected)
        assertFalse(status.running)
        assertEquals("", status.lastError)
        assertEquals(Activity(), status.activity)
        assertEquals(Activity(), engine.activity.value)
        assertFalse(status.firstRunDone)
    }

    @Test
    fun statusReportsAFinishedFirstRunFromStoredRecommendations() = runBlocking {
        close(start(""))
        database { it.recommendations.save(listOf(Recommendation(uri = "spotify:track:a", runId = "run"))) }

        val engine = start("")

        assertTrue(engine.status().firstRunDone)
        assertTrue(engine.status.value.firstRunDone)
    }

    @Test
    fun statusReportsTheStoredLastError() = runBlocking {
        close(start(""))
        database { it.settings.set(SettingKeys.LAST_ERROR, "boom") }

        val engine = start("")

        assertEquals("boom", engine.status().lastError)
        assertEquals("boom", engine.status.value.lastError)
    }

    @Test
    fun startLoginNeedsAClientId() = runBlocking {
        val engine = start("")

        assertTrue(runCatching { engine.startLogin() }.exceptionOrNull() is InvalidRequestException)
    }

    @Test
    fun startLoginUsesPkceWithTheUsersClientId() = runBlocking {
        val engine = start("cid")

        val url = engine.startLogin()

        listOf("client_id=cid", "response_type=code", "redirect_uri=syncloud-mood%3A%2F%2Flogin", "state=", "user-top-read", "playlist-modify-private", "code_challenge_method=S256", "code_challenge=").forEach {
            assertTrue("$url misses $it", url.contains(it))
        }
        val query = url.toHttpUrl()
        assertEquals("cid", query.queryParameter("client_id"))
        assertEquals("syncloud-mood://login", query.queryParameter("redirect_uri"))
        assertEquals(32, query.queryParameter("state")!!.length)
    }

    @Test
    fun pkceLoginExchangesTheVerifierWithoutASecret() = runBlocking {
        val engine = start("cid")
        val authorize = engine.startLogin().toHttpUrl()

        val status = engine.finishLogin("c", authorize.queryParameter("state")!!)

        assertTrue(status.spotifyConnected)
        withTimeout(5000) { engine.status.first { it.spotifyConnected } }
        val form = FormFields.parse(accounts.forms.single())
        assertEquals("cid", form.clientId)
        assertEquals("c", form.code)
        assertEquals("authorization_code", form.grantType)
        assertEquals(authorize.queryParameter("code_challenge"), Pkce(CountingBytes()).challenge(form.codeVerifier))
        assertTrue(accounts.authorizations.isEmpty())
    }

    @Test
    fun finishLoginRejectsUnknownState() = runBlocking {
        val engine = start("cid")

        assertTrue(runCatching { engine.finishLogin("c", "forged") }.exceptionOrNull() is InvalidRequestException)
        assertTrue(runCatching { engine.finishLogin("", "") }.exceptionOrNull() is InvalidRequestException)
    }

    @Test
    fun changingTheClientIdClearsTheLogin() = runBlocking {
        val engine = start("cid")
        login(engine)
        engine.setClientId(" cid ")
        assertTrue("same client id dropped the login", engine.status().spotifyConnected)
        val pending = engine.startLogin().toHttpUrl().queryParameter("state")!!

        engine.setClientId("other")

        assertFalse("new client id kept the old login", engine.status().spotifyConnected)
        withTimeout(5000) { engine.status.first { !it.spotifyConnected } }
        assertEquals("other", engine.startLogin().toHttpUrl().queryParameter("client_id"))
        assertTrue("login started for the old client id finished", runCatching { engine.finishLogin("c", pending) }.exceptionOrNull() is InvalidRequestException)
        close(engine)
        assertEquals("other", database { it.settings.get(SettingKeys.CLIENT_ID) })
    }

    @Test
    fun restartingWithAnotherClientIdLogsOut() = runBlocking {
        val first = start("first")
        login(first)
        close(first)

        val same = start("first")
        assertTrue("restart with the same client id logged out", same.status().spotifyConnected)
        close(same)

        val other = start("second")
        assertFalse("restart with another client id kept the login", other.status().spotifyConnected)
    }

    @Test
    fun refreshNeedsALogin() = runBlocking {
        val engine = start("cid")

        assertTrue(runCatching { engine.refresh() }.exceptionOrNull() is NotConnectedException)
    }

    @Test
    fun recordEventsValidatesAndDefaultsTime() = runBlocking {
        val engine = start("")
        listOf(
            ListenEvent("spotify:track:a", "", "", "loved", 0, 0, ""),
            ListenEvent("spotify:episode:a", "", "", EventKinds.LIKE, 0, 0, ""),
            ListenEvent("spotify:track:a", "", "", EventKinds.LIKE, 0, 0, "yesterday"),
        ).forEach { bad ->
            assertTrue("$bad", runCatching { engine.recordEvents(listOf(bad)) }.exceptionOrNull() is InvalidRequestException)
        }
        val tooMany = List(1001) { ListenEvent("spotify:track:a", "", "", EventKinds.PLAY, 0, 0, "") }
        assertTrue(runCatching { engine.recordEvents(tooMany) }.exceptionOrNull() is InvalidRequestException)

        engine.recordEvents(
            listOf(
                ListenEvent("spotify:track:a", "A", "X", EventKinds.SKIP, 12000, 200000, "2026-12-17T20:00:00.123Z"),
                ListenEvent("spotify:track:a", "A", "X", EventKinds.SKIP, 12000, 200000, "2026-12-17T20:00:00.123Z"),
                ListenEvent("spotify:track:b", "", "", EventKinds.LIKE, -5, -1, ""),
            ),
        )
        close(engine)

        val events = database { it.events.all() }
        assertEquals(2, events.size)
        assertEquals(Instant.parse("2026-12-17T12:00:00Z"), events[0].at)
        assertEquals(0L, events[0].positionMs)
        assertEquals(0L, events[0].durationMs)
        assertEquals(Instant.parse("2026-12-17T20:00:00.123Z"), events[1].at)
    }

    @Test
    fun cubePlayValidatesAxesAndConnection() = runBlocking {
        val engine = start("")
        val all = listOf(Axis("era", 1.0), Axis("mood", 0.0), Axis("energy", 1.0), Axis("obscurity", 0.0), Axis("novelty", 1.0), Axis("electronic", 1.0), Axis("instrumental", 0.0))
        listOf(
            CubeRequestCase("empty", emptyList(), InvalidRequestException::class.java),
            CubeRequestCase("unknown axis", listOf(Axis("tempo", 0.5)), InvalidRequestException::class.java),
            CubeRequestCase("duplicate axis", listOf(Axis("era", 0.5), Axis("era", 0.2)), InvalidRequestException::class.java),
            CubeRequestCase("too many axes", all + Axis("era", 0.0), InvalidRequestException::class.java),
            CubeRequestCase("all seven axes", all, NotConnectedException::class.java),
            CubeRequestCase("axis out of range", listOf(Axis("electronic", -0.1)), InvalidRequestException::class.java),
            CubeRequestCase("not a number", listOf(Axis("electronic", Double.NaN)), InvalidRequestException::class.java),
            CubeRequestCase("valid axes", listOf(Axis("electronic", 1.0), Axis("instrumental", 0.0)), NotConnectedException::class.java),
        ).forEach { case ->
            val error = runCatching { engine.playCube(case.axes) }.exceptionOrNull()
            assertTrue("${case.name}: $error", case.want.isInstance(error))
        }
    }

    @Test
    fun dimensionsInCarouselOrder() = runBlocking {
        val engine = start("")

        val dimensions = engine.dimensions()

        assertEquals(listOf("energy", "mood", "novelty", "electronic", "instrumental", "obscurity", "era"), dimensions.map { it.key })
        dimensions.forEach { assertTrue("labels missing for ${it.key}", it.low.isNotEmpty() && it.high.isNotEmpty()) }
    }

    @Test
    fun startNeedsADirectory() = runBlocking {
        assertTrue(runCatching { start("", File("")) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun aRequestThatTakesTooLongFailsWithAPlainMessage() = runBlocking {
        val engine = start("cid", config = config(requestTimeout = 300.milliseconds))
        val state = engine.startLogin().toHttpUrl().queryParameter("state")!!
        accounts.delayMillis = 1_500

        val error = runCatching { engine.finishLogin("c", state) }.exceptionOrNull()

        assertTrue("$error", error is EngineTimeoutException)
        assertEquals("This took too long, please try again", error!!.message)
    }

    @Test
    fun storageIsMeasuredOnRequest() = runBlocking {
        val engine = start("")
        assertNull(engine.storage.value)

        val stats = engine.measureStorage()

        assertEquals(0L, stats.songs)
        assertTrue("${stats.bytes}", stats.bytes > 0)
        assertEquals(stats, engine.storage.value)
    }
}
