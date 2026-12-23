package org.syncloud.mood.player

import android.graphics.Bitmap
import com.spotify.protocol.types.PlayerContext
import com.spotify.protocol.types.PlayerState
import com.spotify.sdk.android.auth.AuthorizationResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.events.Event
import org.syncloud.mood.events.EventKind
import org.syncloud.mood.events.EventQueue
import org.syncloud.mood.events.PlayerObservation
import org.syncloud.mood.events.TransitionClassifier
import org.syncloud.mood.settings.SettingsStore
import java.time.Instant

class PlayerBridge(
    private val connector: RemoteConnector,
    private val settings: SettingsStore,
    private val events: EventQueue,
    private val classifier: TransitionClassifier,
    private val tracker: ConnectionTracker,
    private val clock: () -> Long,
    private val scope: CoroutineScope,
    private val log: EngineLog,
) {

    private var remote: PlayerRemote? = null
    private var loops: Job? = null
    private var timeout: Job? = null
    private var retry: Job? = null
    private var patience: Job? = null
    private var approver: ((String) -> Unit)? = null
    private var approving = false
    private var connecting = false
    private var attempt = 0
    private var guardUri = ""
    private var guardUntilMs = 0L

    private val connectionState = MutableStateFlow(tracker.status)
    private val playerState = MutableStateFlow(PlayerUiState())
    private val unsaved = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    private val coverState = MutableStateFlow<Bitmap?>(null)

    val connection: StateFlow<ConnectionStatus> = connectionState.asStateFlow()
    val player: StateFlow<PlayerUiState> = playerState.asStateFlow()
    val likeFailures: SharedFlow<Boolean> = unsaved.asSharedFlow()
    val cover: StateFlow<Bitmap?> = coverState.asStateFlow()

    fun start() {
        if (loops?.isActive == true) return
        loops = scope.launch {
            launch {
                events.load()
                while (isActive) {
                    events.flush()
                    delay(FLUSH_INTERVAL_MS)
                }
            }
            launch {
                settings.loaded.first { it }
                if (settings.current.clientId.isNotBlank()) connect(byUser = false, askApproval = false)
                while (isActive) {
                    delay(WATCH_INTERVAL_MS)
                    watch()
                }
            }
            launch {
                while (isActive) {
                    delay(LIBRARY_INTERVAL_MS)
                    refreshLibrary()
                }
            }
        }
    }

    fun stop() {
        loops?.cancel()
        loops = null
        disconnect()
    }

    fun foreground(askApproval: (String) -> Unit) {
        approver = askApproval
        if (loops?.isActive != true || approving || connecting || remote?.isConnected == true) return
        if (settings.current.clientId.isBlank()) return
        log.info("player: back in the foreground, reconnecting")
        tracker.hurry()
        connect(byUser = false, askApproval = false)
    }

    fun background(askApproval: (String) -> Unit) {
        if (approver === askApproval) approver = null
    }

    fun connectByUser() {
        approving = false
        connect(byUser = true, askApproval = true)
    }

    fun approvalFinished(type: AuthorizationResponse.Type, error: String?) {
        approving = false
        log.info("player: Spotify approval finished", "result", type.name.lowercase(), "error", error.orEmpty())
        when (type) {
            AuthorizationResponse.Type.TOKEN, AuthorizationResponse.Type.CODE -> connect(byUser = true, askApproval = false)
            AuthorizationResponse.Type.CANCELLED -> fail(ConnectionProblem.APPROVAL_CANCELLED, "Spotify approval was cancelled", byUser = true)
            else -> fail(
                ConnectionProblem.APPROVAL_REJECTED,
                "Spotify approval failed: " + error.orEmpty().ifBlank { type.name.lowercase() },
                byUser = true,
            )
        }
    }

    fun disconnect() {
        retry?.cancel()
        patience?.cancel()
        timeout?.cancel()
        attempt++
        connecting = false
        approving = false
        release()
        tracker.disconnected()
        publish()
    }

    private fun connect(byUser: Boolean, askApproval: Boolean) {
        if (remote?.isConnected == true) return
        if (connecting && !byUser) return
        retry?.cancel()
        timeout?.cancel()
        release()
        val current = ++attempt
        val clientId = settings.current.clientId.trim()
        if (clientId.isBlank()) {
            fail(ConnectionProblem.NO_CLIENT_ID, "set the Spotify client ID in Settings", byUser)
            return
        }
        if (!connector.isSpotifyInstalled()) {
            fail(ConnectionProblem.NOT_INSTALLED, "the Spotify app is not installed", byUser)
            return
        }
        connecting = true
        tracker.connecting(byUser)
        publish()
        log.info("player: connecting to the Spotify app", "attempt", current, "byUser", byUser)
        timeout = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (current == attempt && connecting) {
                log.warn("player: no answer from the Spotify app", "attempt", current)
                fail(ConnectionProblem.NO_ANSWER, NO_ANSWER_MESSAGE, byUser)
            }
        }
        try {
            connector.connect(
                clientId,
                connected = { appRemote ->
                    scope.launch {
                        if (current == attempt) onConnected(appRemote) else appRemote.disconnect()
                    }
                },
                failed = { error ->
                    scope.launch { if (current == attempt && connecting) onAttemptFailed(error, byUser, askApproval) }
                },
            )
        } catch (e: RuntimeException) {
            onAttemptFailed(e, byUser, askApproval)
        }
    }

    private fun onAttemptFailed(error: Throwable, byUser: Boolean, askApproval: Boolean) {
        log.warn("player: connection attempt failed", "attempt", attempt, "error", trace(error))
        val problem = ConnectionProblem.of(error)
        val ask = approver
        if (problem == ConnectionProblem.NOT_APPROVED && askApproval && ask != null) {
            timeout?.cancel()
            connecting = false
            approving = true
            release()
            log.info("player: asking Spotify to approve the app")
            ask(settings.current.clientId.trim())
            return
        }
        if (problem == ConnectionProblem.NOT_APPROVED && byUser && !askApproval) {
            fail(ConnectionProblem.APPROVAL_REJECTED, "Spotify approved the app, but the Spotify app still refuses it (${error.message})", byUser)
            return
        }
        fail(problem, describe(problem, error), byUser)
    }

    private fun fail(problem: ConnectionProblem, message: String, byUser: Boolean) {
        timeout?.cancel()
        retry?.cancel()
        connecting = false
        release()
        log.warn("player: not connected to the Spotify app", "problem", problem.name, "message", message)
        tracker.failed(problem, message, byUser)
        publish()
        if (problem.retry && loops?.isActive == true) {
            val wait = tracker.retryDelayMs
            log.info("player: trying the Spotify app again", "seconds", wait / 1000)
            retry = scope.launch {
                delay(wait)
                if (!approving) connect(byUser = false, askApproval = false)
            }
        }
    }

    private fun dropped(appRemote: PlayerRemote, reason: String) {
        if (remote !== appRemote) return
        release()
        log.warn("player: lost the Spotify app", "reason", reason)
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        publish()
        connect(byUser = false, askApproval = false)
    }

    private fun publish() {
        connectionState.value = tracker.status
        if (tracker.status.state == ConnectionState.CONNECTED) {
            patience?.cancel()
            return
        }
        if (patience?.isActive == true) return
        val left = tracker.patienceLeftMs() ?: return
        patience = scope.launch {
            delay(left)
            if (!approving) {
                tracker.patienceOver()
                connectionState.value = tracker.status
            }
        }
    }

    fun togglePlay() {
        val appRemote = remote ?: return
        if (playerState.value.paused) appRemote.resume() else appRemote.pause()
    }

    fun next() {
        remote?.skipNext()
    }

    fun play(uri: String): Boolean {
        val appRemote = remote ?: return false
        appRemote.play(uri)
        return true
    }

    fun toggleLike(): Boolean? {
        val state = playerState.value
        if (!state.isTrack) return null
        val appRemote = remote
        if (appRemote == null) {
            log.info("player: like ignored, not connected to the Spotify app")
            return null
        }
        val liked = state.liked != true
        val kind = if (liked) EventKind.LIKE else EventKind.UNLIKE
        val event = eventFor(kind, state.uri)
        guardUri = state.uri
        guardUntilMs = clock() + LIBRARY_GUARD_MS
        playerState.value = playerState.value.let { if (it.uri == state.uri) it.copy(liked = liked) else it }
        val saved: () -> Unit = { scope.launch { onLikeSaved(state, kind, event) } }
        val failed: (Throwable) -> Unit = { error -> scope.launch { onLikeFailed(state, liked, error) } }
        if (liked) appRemote.addToLibrary(state.uri, saved, failed) else appRemote.removeFromLibrary(state.uri, saved, failed)
        return liked
    }

    fun dislike() {
        val state = playerState.value
        if (!state.isTrack) return
        record(EventKind.DISLIKE, state.uri)
        classifier.markDisliked(state.uri)
        remote?.skipNext()
    }

    private fun onLikeSaved(state: PlayerUiState, kind: EventKind, event: Event?) {
        log.info("player: Spotify saved the change", "change", kind.key, "track", state.name)
        if (event == null) {
            log.warn("player: could not record the change", "change", kind.key, "uri", state.uri)
            return
        }
        enqueue(event)
    }

    private fun onLikeFailed(state: PlayerUiState, liked: Boolean, error: Throwable) {
        log.warn("player: Spotify did not save the change", "change", if (liked) "like" else "unlike", "track", state.name, "error", trace(error))
        if (guardUri == state.uri) guardUntilMs = 0L
        playerState.value = playerState.value.let { if (it.uri == state.uri && it.liked == liked) it.copy(liked = state.liked) else it }
        unsaved.tryEmit(liked)
    }

    private fun onConnected(appRemote: PlayerRemote) {
        timeout?.cancel()
        retry?.cancel()
        connecting = false
        approving = false
        release()
        remote = appRemote
        log.info("player: connected to the Spotify app", "attempt", attempt)
        tracker.connected()
        publish()
        appRemote.subscribeToPlayerState(
            event = { state -> scope.launch { onPlayerState(state) } },
            ended = { error -> scope.launch { dropped(appRemote, "the player subscription ended: " + trace(error)) } },
        )
        appRemote.subscribeToPlayerContext { playerContext -> scope.launch { onPlayerContext(playerContext) } }
    }

    private fun trace(error: Throwable): String =
        generateSequence(error) { it.cause }
            .take(3)
            .joinToString(" <- ") { it.javaClass.simpleName + ": " + it.message.orEmpty() }

    private fun release() {
        val appRemote = remote
        remote = null
        appRemote?.disconnect()
    }

    private fun watch() {
        val appRemote = remote ?: return
        if (!appRemote.isConnected) dropped(appRemote, "the Spotify app no longer answers")
    }

    private fun onPlayerContext(playerContext: PlayerContext) {
        playerState.value = playerState.value.copy(
            contextUri = playerContext.uri.orEmpty(),
            contextTitle = playerContext.title.orEmpty(),
        )
    }

    private fun onPlayerState(state: PlayerState) {
        val now = clock()
        val track = state.track
        val observation = PlayerObservation(
            uri = track?.uri.orEmpty(),
            name = track?.name.orEmpty(),
            artist = track?.artist?.name.orEmpty(),
            durationMs = track?.duration ?: 0L,
            positionMs = state.playbackPosition,
            paused = state.isPaused,
        )
        classifier.observe(observation, now).forEach(::enqueue)
        val previous = playerState.value
        val sameTrack = previous.uri == observation.uri
        val imageUri = track?.imageUri?.raw.orEmpty()
        playerState.value = PlayerUiState(
            uri = observation.uri,
            name = observation.name,
            artist = observation.artist,
            album = track?.album?.name.orEmpty(),
            durationMs = observation.durationMs,
            positionMs = observation.positionMs,
            updatedAtMs = now,
            paused = observation.paused,
            liked = if (sameTrack) previous.liked else null,
            imageUri = imageUri,
            shuffling = state.playbackOptions?.isShuffling ?: false,
            contextUri = previous.contextUri,
            contextTitle = previous.contextTitle,
        )
        if (previous.imageUri != imageUri) {
            coverState.value = null
            loadCover(imageUri)
        }
        refreshLibrary()
    }

    private fun loadCover(imageUri: String) {
        val appRemote = remote ?: return
        if (imageUri.isBlank()) return
        appRemote.image(imageUri) { bitmap ->
            scope.launch {
                if (playerState.value.imageUri == imageUri) coverState.value = bitmap
            }
        }
    }

    private fun refreshLibrary() {
        val appRemote = remote ?: return
        val state = playerState.value
        if (!state.isTrack) return
        val uri = state.uri
        appRemote.libraryState(uri) { added ->
            scope.launch { onLibraryState(uri, added) }
        }
    }

    private fun onLibraryState(uri: String, added: Boolean) {
        val state = playerState.value
        if (state.uri != uri) return
        if (uri == guardUri && clock() < guardUntilMs) return
        val known = state.liked
        playerState.value = state.copy(liked = added)
        if (known != null && known != added) {
            record(if (added) EventKind.LIKE else EventKind.UNLIKE, uri)
        }
    }

    private fun record(kind: EventKind, uri: String) {
        val event = eventFor(kind, uri)
        if (event == null) {
            log.warn("player: could not record the event", "kind", kind.key, "uri", uri)
            return
        }
        enqueue(event)
    }

    private fun eventFor(kind: EventKind, uri: String): Event? {
        val now = clock()
        return classifier.currentTrack
            ?.takeIf { it.uri == uri }
            ?.let { classifier.eventForCurrent(kind, now) }
            ?: playerState.value.takeIf { it.uri == uri }?.let { state ->
                Event(
                    uri = state.uri,
                    name = state.name,
                    artist = state.artist,
                    kind = kind,
                    positionMs = state.positionAt(now),
                    durationMs = state.durationMs,
                    at = Instant.ofEpochMilli(now).toString(),
                )
            }
    }

    private fun enqueue(event: Event) {
        scope.launch {
            events.add(event)
            events.flush()
        }
    }

    private fun describe(problem: ConnectionProblem, error: Throwable): String = when (problem) {
        ConnectionProblem.NOT_INSTALLED -> "the Spotify app is not installed"
        ConnectionProblem.NOT_LOGGED_IN -> "log in to the Spotify app first"
        ConnectionProblem.NOT_APPROVED ->
            "Spotify has not approved the app yet; tap Connect Spotify app (${error.message})"
        ConnectionProblem.APPROVAL_REJECTED -> "Spotify rejected the app (${error.message ?: error.javaClass.simpleName})"
        else -> error.message ?: error.javaClass.simpleName
    }

    private companion object {
        const val FLUSH_INTERVAL_MS = 30_000L
        const val WATCH_INTERVAL_MS = 5_000L
        const val LIBRARY_INTERVAL_MS = 20_000L
        const val LIBRARY_GUARD_MS = 5_000L
        const val CONNECT_TIMEOUT_MS = 30_000L
        const val NO_ANSWER_MESSAGE = "the Spotify app did not answer; open Spotify once, come back and tap Connect Spotify app"
    }
}
