package org.syncloud.mood.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withTimeoutOrNull
import org.syncloud.mood.engine.cube.Axis
import org.syncloud.mood.engine.cube.AxesValidation
import org.syncloud.mood.engine.cube.CubeService
import org.syncloud.mood.engine.cube.Dimension
import org.syncloud.mood.engine.cube.Dimensions
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.InvalidRequestException
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.engine.recommend.Phase
import org.syncloud.mood.engine.recommend.Recommender
import org.syncloud.mood.engine.spotify.Pkce
import org.syncloud.mood.engine.spotify.SpotifyOAuth
import org.syncloud.mood.engine.spotify.TokenSource
import org.syncloud.mood.engine.storage.StorageMeter
import org.syncloud.mood.engine.storage.StorageStats
import org.syncloud.mood.engine.store.EventsTable
import org.syncloud.mood.engine.store.RecommendationsTable
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.store.SettingsTable
import org.syncloud.mood.engine.textkey.Whitespace
import org.syncloud.mood.engine.time.Instants
import java.time.Instant
import kotlin.time.Duration

class MoodEngine(
    private val settings: SettingsTable,
    private val events: EventsTable,
    private val recommendations: RecommendationsTable,
    private val oauth: SpotifyOAuth,
    private val tokens: TokenSource,
    private val states: AuthStates,
    private val pkce: Pkce,
    private val recommender: Recommender,
    private val cube: CubeService,
    private val meter: StorageMeter,
    private val scope: CoroutineScope,
    private val requestTimeout: Duration,
    private val now: () -> Instant,
    private val log: EngineLog,
) {

    private val activityState = MutableStateFlow(Activity())
    private val statusState = MutableStateFlow(EngineStatus())

    val activity: StateFlow<Activity> = activityState.asStateFlow()
    val status: StateFlow<EngineStatus> = statusState.asStateFlow()
    val storage: StateFlow<StorageStats?> = meter.stats

    suspend fun start(clientId: String) {
        setClientId(clientId)
        val current = status()
        activityState.value = current.activity
        statusState.value = current
        combine(recommender.activity, cube.warming) { activity, warming -> merge(activity, warming) }
            .onEach { activityState.value = it }
            .launchIn(scope)
        combine(tokens.connection, recommender.running, recommender.lastError, activityState, recommender.completed) { connected, running, lastError, activity, completed ->
            EngineStatus(connected, running, lastError, activity, completed)
        }
            .onEach { statusState.value = it }
            .launchIn(scope)
    }

    suspend fun status(): EngineStatus {
        val connected = tokens.isConnected()
        val lastError = settings.get(SettingKeys.LAST_ERROR)
        recommender.rememberLastError(lastError)
        recommender.rememberCompleted(recommendations.any())
        return EngineStatus(connected, recommender.isRunning(), lastError, merge(recommender.activity.value, cube.warming.value), recommender.completed.value)
    }

    fun dimensions(): List<Dimension> = Dimensions.ALL

    suspend fun measureStorage(): StorageStats = onEngine(requestTimeout) { meter.measure() }

    suspend fun startLogin(): String = onEngine(requestTimeout) {
        if (!oauth.configured()) throw InvalidRequestException("the Spotify client ID is not configured")
        val verifier = pkce.newVerifier()
        val state = states.issue(verifier)
        oauth.authCodeUrl(state, pkce.challenge(verifier))
    }

    suspend fun finishLogin(code: String, state: String): EngineStatus = onEngine(requestTimeout) {
        if (code.isEmpty() || state.isEmpty()) throw InvalidRequestException("code and state are required")
        val verifier = states.consume(state) ?: throw InvalidRequestException("unknown or expired state, start the login again")
        val token = try {
            oauth.exchange(code, verifier)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw InvalidRequestException(Failures.message(e))
        }
        if (token.refreshToken.isEmpty()) throw InvalidRequestException("spotify returned no refresh token")
        tokens.store(token)
        log.info("spotify connected", "scopes", token.scope)
        recommender.start()
        status()
    }

    suspend fun setClientId(clientId: String) {
        onEngine(null) { applyClientId(clientId) }
    }

    suspend fun refresh() {
        onEngine(null) {
            if (!tokens.isConnected()) throw NotConnectedException()
            recommender.runOrWait()
            cube.warmWait()
        }
    }

    suspend fun playCube(axes: List<Axis>): CubePlay = onEngine(requestTimeout) {
        AxesValidation.validate(axes)
        if (!tokens.isConnected()) throw NotConnectedException()
        val result = cube.play(axes)
        CubePlay(result.playlistUri, result.started, result.exact, result.relaxed, result.picks.map { it.point.uri })
    }

    suspend fun recordEvents(events: List<ListenEvent>) {
        onEngine(requestTimeout) {
            if (events.size > MAX_EVENTS) throw InvalidRequestException("at most $MAX_EVENTS events per request")
            val parsed = events.mapIndexed { i, ev -> parse(i, ev) }
            this.events.add(parsed)
            cube.invalidate()
        }
    }

    private fun parse(index: Int, ev: ListenEvent): Event {
        if (!EventKinds.isKind(ev.kind)) throw InvalidRequestException("event $index has unknown kind \"${ev.kind}\"")
        if (!ev.uri.startsWith("spotify:track:")) throw InvalidRequestException("event $index uri must be a spotify:track: uri")
        val at = if (ev.at.isEmpty()) {
            now()
        } else {
            try {
                Instants.parse(ev.at)
            } catch (e: Exception) {
                throw InvalidRequestException("event $index has invalid time \"${ev.at}\"")
            }
        }
        return Event(
            uri = ev.uri,
            name = ev.name,
            artist = ev.artist,
            kind = ev.kind,
            positionMs = maxOf(ev.positionMs, 0),
            durationMs = maxOf(ev.durationMs, 0),
            at = at,
        )
    }

    private suspend fun applyClientId(raw: String) {
        val clientId = Whitespace.trim(raw)
        val stored = settings.get(SettingKeys.CLIENT_ID)
        if (stored == clientId) {
            oauth.setClientId(clientId)
            return
        }
        states.clear()
        tokens.clear()
        oauth.setClientId(clientId)
        settings.set(SettingKeys.CLIENT_ID, clientId)
        log.info("spotify client id changed, stored login cleared")
    }

    private fun merge(current: Activity, warming: Boolean): Activity =
        if (current.phase == Phase.IDLE && warming) Activity(phase = Phase.POOL) else current

    private suspend fun <T> onEngine(timeout: Duration?, block: suspend () -> T): T {
        val work = scope.async {
            if (timeout == null) {
                block()
            } else {
                val done = withTimeoutOrNull(timeout) { Completed(block()) } ?: throw EngineTimeoutException()
                done.value
            }
        }
        return work.await()
    }

    private companion object {
        const val MAX_EVENTS = 1000
    }
}
