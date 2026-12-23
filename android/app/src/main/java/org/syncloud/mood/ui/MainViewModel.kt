package org.syncloud.mood.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.syncloud.mood.engine.cube.Axis
import org.syncloud.mood.engine.model.NotFoundException
import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.circle.CirclePath
import org.syncloud.mood.cube.Carousel
import org.syncloud.mood.cube.MatchQuality
import org.syncloud.mood.cube.DefaultDimensions
import org.syncloud.mood.cube.FaceAxes
import org.syncloud.mood.cube.FaceChoice
import org.syncloud.mood.cube.PlatePoint
import org.syncloud.mood.host.EngineHost
import org.syncloud.mood.host.EngineUnavailableException
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.player.PlayerBridge
import org.syncloud.mood.refresh.RefreshScheduler
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.settings.SettingsStore
import org.syncloud.mood.setup.ClientIdCheck
import org.syncloud.mood.setup.LoginCallback
import org.syncloud.mood.setup.LoginOutcome
import org.syncloud.mood.setup.SetupFacts
import org.syncloud.mood.setup.SetupProgress
import org.syncloud.mood.setup.SetupStep
import org.syncloud.mood.setup.SetupStore

class MainViewModel(
    private val bridge: PlayerBridge,
    private val settingsStore: SettingsStore,
    private val engines: EngineHost,
    private val setupStore: SetupStore,
    private val loginCallback: LoginCallback,
    private val scheduler: RefreshScheduler,
) : ViewModel() {

    private val state = MutableStateFlow(MainUiState())
    private val cubeState = MutableStateFlow(CubeUiState())
    private val activityState = MutableStateFlow(Activity())
    private val loadedState = MutableStateFlow(false)
    private var started = false
    private var quality: Job? = null

    val ui: StateFlow<MainUiState> = state.asStateFlow()
    val loaded: StateFlow<Boolean> = loadedState.asStateFlow()
    val settings = settingsStore.settings
    val host = engines.status
    val activity: StateFlow<Activity> = activityState.asStateFlow()
    val setup: StateFlow<SetupProgress> = setupStore.progress
    val login: StateFlow<LoginOutcome?> = loginCallback.outcome
    val player = bridge.player
    val cover = bridge.cover
    val connection = bridge.connection
    val cube: StateFlow<CubeUiState> = cubeState.asStateFlow()
    var carousel by mutableStateOf(Carousel(DefaultDimensions.ALL))
        private set
    var face by mutableStateOf(carousel.defaultFace())
        private set

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            settingsStore.loaded.first { it }
            setupStore.loaded.first { it }
            loadedState.value = true
        }
        viewModelScope.launch { followEngine() }
        viewModelScope.launch {
            bridge.likeFailures.collect { liked ->
                message(if (liked) "Couldn't save to your Liked Songs" else "Couldn't remove from your Liked Songs")
            }
        }
    }

    private suspend fun followEngine() {
        val engine = try {
            engines.await()
        } catch (e: EngineUnavailableException) {
            return
        }
        viewModelScope.launch { engine.activity.collect { activityState.value = it } }
        viewModelScope.launch { engine.storage.collect { stats -> state.update { it.copy(storage = stats) } } }
        engine.status.collect { status -> state.update { it.copy(status = status) } }
    }

    fun loadCube() {
        viewModelScope.launch {
            try {
                val dimensions = engines.await().dimensions()
                val next = Carousel(dimensions)
                carousel = next
                if (!next.contains(face)) face = next.defaultFace()
                cubeState.update { it.copy(dimensions = next.dimensions, error = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cubeState.update { it.copy(error = describe(e)) }
            }
        }
    }

    fun measureStorage() {
        if (engines.status.value.stage != HostStage.READY) return
        viewModelScope.launch {
            try {
                engines.await().measureStorage()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message(describe(e))
            }
        }
    }

    fun turnFace(next: FaceAxes) {
        face = next
    }

    fun playCube(chosen: FaceAxes, point: PlatePoint) {
        if (cubeState.value.loading) return
        cubeState.update { it.copy(choice = FaceChoice(chosen, point)) }
        play(listOf(Axis(chosen.xKey, decimal(point.u)), Axis(chosen.yKey, decimal(point.v))), continuous = true)
    }

    fun setCircle(path: CirclePath) {
        cubeState.update { it.copy(circle = path) }
    }

    fun playCircle(path: CirclePath) {
        if (path.isEmpty || cubeState.value.loading) return
        cubeState.update { it.copy(circle = path) }
        play(path.axes(), continuous = false)
    }

    private fun play(axes: List<Axis>, continuous: Boolean) {
        quality?.cancel()
        cubeState.update { it.copy(loading = true, label = "") }
        viewModelScope.launch {
            try {
                val response = engines.await().playCube(axes)
                val target = response.playlistUri.ifBlank { response.uris.firstOrNull().orEmpty() }
                if (response.uris.isEmpty() && target.isBlank()) {
                    showQuality(noSongs(continuous))
                } else {
                    if (!response.started && !bridge.play(target)) message("Spotify app not connected")
                    showQuality(MatchQuality.text(response.exact, response.relaxed, response.uris.size, continuous))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NotFoundException) {
                showQuality(noSongs(continuous))
            } catch (e: Exception) {
                message(describe(e))
            } finally {
                cubeState.update { it.copy(loading = false) }
            }
        }
    }

    private fun noSongs(cube: Boolean): String =
        NoSongsText.of(activityState.value, state.value.status?.firstRunDone == true, cube)

    private fun showQuality(text: String) {
        cubeState.update { it.copy(label = text) }
        if (text.isBlank()) return
        quality = viewModelScope.launch {
            delay(QUALITY_MILLIS)
            cubeState.update { if (it.label == text) it.copy(label = "") else it }
        }
    }

    fun saveClientId(clientId: String) = task("Saving the client ID…") {
        if (applyClientId(clientId)) setupStore.save(setupStore.current.afterClientIdChange())
    }

    fun submitClientId(clientId: String) = task("Saving the client ID…") {
        applyClientId(clientId)
        setupStore.save(setupStore.current.next(SetupFacts(clientIdSaved = true)))
    }

    private suspend fun applyClientId(clientId: String): Boolean {
        val trimmed = ClientIdCheck.clean(clientId)
        if (!ClientIdCheck.valid(trimmed)) throw IllegalArgumentException(ClientIdCheck.problem(trimmed) ?: "Paste the Client ID first")
        if (trimmed == settingsStore.current.clientId) return false
        engines.await().setClientId(trimmed)
        settingsStore.save(settingsStore.current.copy(clientId = trimmed))
        loginCallback.clear()
        return true
    }

    fun setupNext(facts: SetupFacts) {
        setupStore.save(setupStore.current.next(facts))
    }

    fun setupBack() {
        setupStore.save(setupStore.current.back())
    }

    fun reuseExistingApp() {
        setupStore.save(setupStore.current.reuseExistingApp())
    }

    fun skipSpotifyApp() {
        setupStore.save(setupStore.current.skipSpotifyApp())
    }

    fun goToSetupStep(step: SetupStep) {
        setupStore.save(setupStore.current.goTo(step))
    }

    fun restartSetup() {
        setupStore.save(setupStore.current.restart())
    }

    fun setMainView(view: MainView) {
        settingsStore.save(settingsStore.current.copy(mainView = view))
    }

    fun logIn() = task("Asking for a Spotify login link…") {
        loginCallback.clear()
        val url = engines.await().startLogin()
        if (url.isBlank()) throw IllegalStateException("No Spotify login link came back")
        state.update { it.copy(link = url) }
    }

    fun linkOpened() {
        state.update { it.copy(link = "") }
    }

    fun startRun() {
        scheduler.runNow()
    }

    fun togglePlay() = bridge.togglePlay()

    fun next() = bridge.next()

    fun toggleLike() {
        when (bridge.toggleLike()) {
            true -> message("Saved to your Liked Songs")
            false -> message("Removed from your Liked Songs")
            null -> message("Spotify app not connected")
        }
    }

    fun dislikeAndSkip() {
        if (!player.value.isTrack) return
        bridge.dislike()
        message("Won't play that again")
    }

    fun dismissMessage() {
        state.update { it.copy(message = "") }
    }

    private fun message(text: String) {
        state.update { it.copy(message = text) }
    }

    private fun task(label: String, block: suspend () -> Unit) {
        if (state.value.busy.isNotEmpty()) return
        state.update { it.copy(busy = label) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message(describe(e))
            } finally {
                state.update { it.copy(busy = "") }
            }
        }
    }

    private fun describe(error: Exception): String = error.message ?: error.javaClass.simpleName

    private fun decimal(value: Float): Double = value.toString().toDouble()

    private companion object {
        const val QUALITY_MILLIS = 6_000L
    }
}
