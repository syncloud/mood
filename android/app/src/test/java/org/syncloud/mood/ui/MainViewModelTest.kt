package org.syncloud.mood.ui

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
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
import org.syncloud.mood.circle.CircleNodes
import org.syncloud.mood.circle.CirclePath
import org.syncloud.mood.cube.DefaultDimensions
import org.syncloud.mood.cube.PlatePoint
import org.syncloud.mood.engine.analysis.Embedder
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.model.Recommendation
import org.syncloud.mood.engine.model.Token
import org.syncloud.mood.engine.mood.AccountsDispatcher
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.host.EngineLauncher
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.settings.Settings
import org.syncloud.mood.setup.LoginOutcome
import org.syncloud.mood.setup.SetupFacts
import org.syncloud.mood.setup.SetupProgress
import org.syncloud.mood.setup.SetupStep
import java.io.File
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val engines = LocalEngineLauncher(scope)
    private val server = MockWebServer()
    private val served = mutableListOf<LocalEngineLauncher>()

    @Before
    fun mainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.dispatcher = AccountsDispatcher()
        server.start()
    }

    @After
    fun stop() = runBlocking {
        scope.coroutineContext.job.cancelAndJoin()
        engines.close()
        served.forEach { it.close() }
        server.shutdown()
        Dispatchers.resetMain()
    }

    private fun rig(launcher: EngineLauncher = engines): ViewModelFixture {
        val rig = ViewModelFixture(folder.root, launcher, scope)
        rig.settings.load()
        rig.settings.save(Settings(CLIENT_ID))
        rig.setup.load()
        return rig
    }

    private suspend fun <T> eventually(block: suspend () -> T): T = withTimeout(TIMEOUT_MS) { block() }

    private suspend fun loggedInRig(firstRunDone: Boolean): ViewModelFixture {
        val db = Database.open(BundledSQLiteDriver(), File(folder.root, "mood.db").path, Dispatchers.IO, Embedder.DIMENSIONS)
        try {
            db.settings.set(SettingKeys.CLIENT_ID, CLIENT_ID)
            db.tokens.save(Token("access", "refresh", Instant.parse("2999-01-01T00:00:00Z")))
            if (firstRunDone) db.recommendations.save(listOf(Recommendation(uri = "spotify:track:done", runId = "run")))
        } finally {
            db.close()
        }
        val launcher = LocalEngineLauncher(
            scope,
            Config(
                spotifyApiUrl = server.url("/v1").toString(),
                spotifyTokenUrl = server.url(AccountsDispatcher.TOKEN_PATH).toString(),
                deezerUrl = server.url("/deezer").toString(),
                musicBrainzUrl = server.url("/musicbrainz").toString(),
                listenBrainzUrl = server.url("/listenbrainz").toString(),
            ),
        )
        served += launcher
        val rig = rig(launcher)
        rig.host.start()
        rig.model.start()
        eventually { rig.model.ui.first { it.status?.spotifyConnected == true && it.status?.firstRunDone == firstRunDone } }
        return rig
    }

    @Test
    fun theScreenWaitsForTheStoredSettings() = runBlocking {
        val rig = ViewModelFixture(folder.root, engines, scope)
        rig.model.start()
        assertFalse(rig.model.loaded.value)

        rig.settings.load()
        assertFalse(rig.model.loaded.value)
        rig.setup.load()

        assertTrue(eventually { rig.model.loaded.first { it } })
    }

    @Test
    fun theEngineIsFollowedOnlyOnceStarted() = runBlocking {
        val rig = rig()
        rig.host.start()
        eventually { rig.host.await() }
        assertNull(rig.model.ui.value.status)

        rig.model.start()

        val ui = eventually { rig.model.ui.first { it.status != null } }
        assertFalse(ui.status!!.spotifyConnected)
    }

    @Test
    fun logInHandsTheLinkOverOnce() = runBlocking {
        val rig = rig()
        rig.host.start()
        rig.model.start()
        rig.login.handle("syncloud-mood://login?error=access_denied")
        assertEquals(LoginOutcome(false, "access_denied"), rig.model.login.value)

        rig.model.logIn()

        val ui = eventually { rig.model.ui.first { it.link.isNotBlank() && it.busy.isEmpty() } }
        assertTrue(ui.link, ui.link.startsWith("https://accounts.spotify.com/authorize"))
        assertNull(rig.model.login.value)
        rig.model.linkOpened()
        assertEquals("", rig.model.ui.value.link)
    }

    @Test
    fun anEngineThatCannotStartIsExplainedOnLogIn() = runBlocking {
        val rig = rig(FailingLauncher("The analysis models did not load: oom"))
        rig.host.start()
        rig.model.start()

        rig.model.logIn()

        val ui = eventually { rig.model.ui.first { it.message.isNotBlank() && it.busy.isEmpty() } }
        assertEquals("The analysis models did not load: oom", ui.message)
        assertEquals("", ui.link)
        assertNull(ui.status)
    }

    @Test
    fun aNewClientIdLogsOutAndResumesAtTheAndroidPackageStep() = runBlocking {
        val rig = rig()
        rig.setup.save(SetupProgress(SetupStep.DONE, finished = true))
        rig.host.start()
        rig.model.start()
        rig.login.handle("syncloud-mood://login?error=access_denied")

        rig.model.saveClientId(OTHER_CLIENT_ID)

        eventually { rig.model.ui.first { it.busy.isEmpty() } }
        assertEquals("", rig.model.ui.value.message)
        assertEquals(OTHER_CLIENT_ID, rig.settings.current.clientId)
        assertEquals(SetupProgress(SetupStep.ANDROID_PACKAGE), rig.setup.current)
        assertNull(rig.model.login.value)
    }

    @Test
    fun aMistypedClientIdIsExplained() = runBlocking {
        val rig = rig()
        rig.model.start()

        rig.model.saveClientId("xyz")

        val ui = eventually { rig.model.ui.first { it.message.isNotBlank() } }
        assertEquals("Only digits and a to f. Copy it again.", ui.message)
        assertEquals(CLIENT_ID, rig.settings.current.clientId)
    }

    @Test
    fun oneTaskRunsAtATime() = runBlocking {
        val rig = rig()
        rig.model.start()

        rig.model.logIn()
        rig.model.saveClientId(OTHER_CLIENT_ID)

        assertEquals("Asking for a Spotify login link…", rig.model.ui.value.busy)
        assertEquals(CLIENT_ID, rig.settings.current.clientId)
    }

    @Test
    fun likingWithoutTheSpotifyAppSaysSo() = runBlocking {
        val rig = rig()
        rig.model.start()

        rig.model.toggleLike()

        assertEquals("Spotify app not connected", rig.model.ui.value.message)
        rig.model.dismissMessage()
        assertEquals("", rig.model.ui.value.message)
    }

    @Test
    fun playingWhileLoggedOutSaysWhy() = runBlocking {
        val rig = rig()
        rig.host.start()
        rig.model.start()

        rig.model.playCube(rig.model.face, PlatePoint(0.5f, 0.5f))

        eventually { rig.model.cube.first { !it.loading } }
        assertEquals(NotConnectedException().message, rig.model.ui.value.message)
    }

    @Test
    fun aSpotWithoutSongsBeforeTheFirstRunIsExplainedInPlace() = runBlocking {
        val rig = loggedInRig(firstRunDone = false)

        rig.model.playCube(rig.model.face, PlatePoint(0.5f, 0.5f))

        val cube = eventually { rig.model.cube.first { !it.loading && it.label.isNotBlank() } }
        assertEquals("No songs here yet, the first run hasn't finished", cube.label)
        assertEquals("", rig.model.ui.value.message)
    }

    @Test
    fun aSpotWithoutSongsAfterTheFirstRunSuggestsAnother() = runBlocking {
        val rig = loggedInRig(firstRunDone = true)

        rig.model.playCube(rig.model.face, PlatePoint(0.5f, 0.5f))

        val cube = eventually { rig.model.cube.first { !it.loading && it.label.isNotBlank() } }
        assertEquals("No songs near this spot, try another or turn the cube", cube.label)
        assertEquals("", rig.model.ui.value.message)
    }

    @Test
    fun wordsWithoutSongsSuggestFewerWords() = runBlocking {
        val rig = loggedInRig(firstRunDone = true)

        rig.model.playCircle(CirclePath(CircleNodes.of(DefaultDimensions.ALL).take(2)))

        val cube = eventually { rig.model.cube.first { !it.loading && it.label.isNotBlank() } }
        assertEquals("No songs for these words, try fewer words", cube.label)
        assertEquals("", rig.model.ui.value.message)
    }

    @Test
    fun startingTheRunAsksTheScheduler() = runBlocking {
        val rig = rig()
        rig.model.start()

        rig.model.startRun()

        assertEquals(1, rig.scheduler.now)
    }

    @Test
    fun storageIsShownOnceMeasured() = runBlocking {
        val rig = rig()
        rig.host.start()
        eventually { rig.host.await() }
        rig.model.start()
        assertNull(rig.model.ui.value.storage)

        rig.model.measureStorage()

        val ui = eventually { rig.model.ui.first { it.storage != null } }
        assertEquals(0L, ui.storage!!.songs)
    }

    @Test
    fun aViewChosenInTheWizardIsSavedAtOnceAndKept() = runBlocking {
        val rig = rig()
        rig.setup.save(SetupProgress(SetupStep.CHOOSE_VIEW))
        rig.model.start()
        assertEquals(MainView.CUBE, rig.model.settings.value.mainView)

        rig.model.setMainView(MainView.CIRCLE)

        assertEquals(Settings(CLIENT_ID, MainView.CIRCLE), rig.settings.current)
        assertEquals(MainView.CIRCLE, rig.model.settings.value.mainView)
        assertEquals(SetupProgress(SetupStep.CHOOSE_VIEW), rig.setup.current)

        rig.model.setupNext(SetupFacts())
        rig.model.setupNext(SetupFacts())

        assertEquals(SetupProgress(SetupStep.DONE, finished = true), rig.setup.current)
        assertEquals(Settings(CLIENT_ID, MainView.CIRCLE), rig.settings.current)
    }

    @Test
    fun theCubeCanBeChosenBackBeforeFinishing() = runBlocking {
        val rig = rig()
        rig.setup.save(SetupProgress(SetupStep.CHOOSE_VIEW))
        rig.model.start()

        rig.model.setMainView(MainView.CIRCLE)
        rig.model.setMainView(MainView.CUBE)

        assertEquals(Settings(CLIENT_ID, MainView.CUBE), rig.model.settings.value)
    }

    private companion object {
        const val CLIENT_ID = "0123456789abcdef0123456789abcdef"
        const val OTHER_CLIENT_ID = "fedcba9876543210fedcba9876543210"
        const val TIMEOUT_MS = 20_000L
    }
}
