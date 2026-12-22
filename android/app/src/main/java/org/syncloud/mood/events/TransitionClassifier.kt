package org.syncloud.mood.events

import java.time.Instant

class TransitionClassifier {

    private var current: TrackSnapshot? = null

    val currentTrack: TrackSnapshot?
        get() = current

    fun observe(observation: PlayerObservation, nowMs: Long): List<Event> {
        val previous = current
        if (!observation.uri.startsWith(TRACK_PREFIX)) {
            current = null
            return listOfNotNull(previous?.let { ending(it, nowMs) })
        }
        if (previous != null && previous.uri == observation.uri) {
            return continuing(previous, observation, nowMs)
        }
        val started = start(observation, nowMs)
        current = started
        return listOfNotNull(previous?.let { ending(it, nowMs) }, event(started, EventKind.PLAY, observation.positionMs, nowMs))
    }

    fun markDisliked(uri: String): Boolean {
        val track = current ?: return false
        if (track.uri != uri) return false
        current = track.copy(disliked = true)
        return true
    }

    fun eventForCurrent(kind: EventKind, nowMs: Long): Event? =
        current?.let { event(it, kind, it.positionAt(nowMs), nowMs) }

    private fun continuing(previous: TrackSnapshot, observation: PlayerObservation, nowMs: Long): List<Event> {
        val reached = previous.reachedAt(nowMs)
        val restarted = !observation.paused &&
            observation.positionMs < RESTART_WINDOW_MS &&
            isComplete(reached, previous.durationMs) &&
            !previous.disliked
        if (restarted) {
            val started = start(observation, nowMs)
            current = started
            return listOf(
                event(previous, EventKind.COMPLETE, reached, nowMs),
                event(started, EventKind.PLAY, observation.positionMs, nowMs),
            )
        }
        current = previous.copy(
            name = observation.name.ifBlank { previous.name },
            artist = observation.artist.ifBlank { previous.artist },
            durationMs = if (observation.durationMs > 0) observation.durationMs else previous.durationMs,
            positionMs = observation.positionMs,
            observedAtMs = nowMs,
            paused = observation.paused,
            furthestMs = maxOf(previous.furthestMs, previous.positionAt(nowMs)),
        )
        return emptyList()
    }

    private fun ending(track: TrackSnapshot, nowMs: Long): Event? {
        if (track.disliked) return null
        val reached = track.reachedAt(nowMs)
        val kind = if (isComplete(reached, track.durationMs)) EventKind.COMPLETE else EventKind.SKIP
        val position = if (kind == EventKind.COMPLETE) reached else track.positionAt(nowMs)
        return event(track, kind, position, nowMs)
    }

    private fun start(observation: PlayerObservation, nowMs: Long): TrackSnapshot = TrackSnapshot(
        uri = observation.uri,
        name = observation.name,
        artist = observation.artist,
        durationMs = observation.durationMs,
        positionMs = observation.positionMs,
        observedAtMs = nowMs,
        paused = observation.paused,
        furthestMs = observation.positionMs,
        disliked = false,
    )

    private fun isComplete(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0) return false
        return positionMs >= durationMs - COMPLETE_TAIL_MS || positionMs * 10 >= durationMs * 9
    }

    private fun event(track: TrackSnapshot, kind: EventKind, positionMs: Long, nowMs: Long): Event = Event(
        uri = track.uri,
        name = track.name,
        artist = track.artist,
        kind = kind,
        positionMs = positionMs,
        durationMs = track.durationMs,
        at = Instant.ofEpochMilli(nowMs).toString(),
    )

    private companion object {
        const val TRACK_PREFIX = "spotify:track:"
        const val COMPLETE_TAIL_MS = 10_000L
        const val RESTART_WINDOW_MS = 5_000L
    }
}
