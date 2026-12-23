package org.syncloud.mood.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionClassifierTest {

    private val first = PlayerObservation("spotify:track:first", "First", "Artist A", 200_000, 0, false)
    private val second = PlayerObservation("spotify:track:second", "Second", "Artist B", 180_000, 0, false)

    @Test
    fun firstTrackEmitsPlay() {
        val classifier = TransitionClassifier()

        val events = classifier.observe(first, 1_000)

        assertEquals(listOf(EventKind.PLAY), events.map { it.kind })
        assertEquals("spotify:track:first", events[0].uri)
        assertEquals("Artist A", events[0].artist)
        assertEquals(200_000L, events[0].durationMs)
        assertEquals("1970-01-01T00:00:01Z", events[0].at)
    }

    @Test
    fun trackPlayedToTheEndIsComplete() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)

        val events = classifier.observe(second, 199_000)

        assertEquals(listOf(EventKind.COMPLETE, EventKind.PLAY), events.map { it.kind })
        assertEquals("spotify:track:first", events[0].uri)
        assertEquals(199_000L, events[0].positionMs)
        assertEquals("spotify:track:second", events[1].uri)
    }

    @Test
    fun ninetyPercentCountsAsComplete() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)

        val events = classifier.observe(second, 181_000)

        assertEquals(EventKind.COMPLETE, events[0].kind)
    }

    @Test
    fun leavingEarlyIsSkipWithPosition() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)

        val events = classifier.observe(second, 25_000)

        assertEquals(listOf(EventKind.SKIP, EventKind.PLAY), events.map { it.kind })
        assertEquals(25_000L, events[0].positionMs)
    }

    @Test
    fun dislikedTrackIsNotReportedAgainWhenLeft() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)
        assertTrue(classifier.markDisliked("spotify:track:first"))

        val events = classifier.observe(second, 10_000)

        assertEquals(listOf(EventKind.PLAY), events.map { it.kind })
    }

    @Test
    fun pausedTimeDoesNotCountAsListening() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)
        classifier.observe(first.copy(positionMs = 30_000, paused = true), 30_000)

        val events = classifier.observe(second, 600_000)

        assertEquals(EventKind.SKIP, events[0].kind)
        assertEquals(30_000L, events[0].positionMs)
    }

    @Test
    fun seekingBackAfterTheEndStillCountsAsComplete() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)
        classifier.observe(first.copy(positionMs = 60_000), 195_000)

        val events = classifier.observe(second, 200_000)

        assertEquals(EventKind.COMPLETE, events[0].kind)
    }

    @Test
    fun episodeEndsPreviousTrackWithoutPlay() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)

        val events = classifier.observe(PlayerObservation("spotify:episode:x", "Episode", "Show", 1_000_000, 0, false), 20_000)

        assertEquals(listOf(EventKind.SKIP), events.map { it.kind })
        assertEquals(null, classifier.currentTrack)
    }

    @Test
    fun repeatOneRestartIsCompleteThenPlay() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)

        val events = classifier.observe(first.copy(positionMs = 500), 200_500)

        assertEquals(listOf(EventKind.COMPLETE, EventKind.PLAY), events.map { it.kind })
        assertEquals("spotify:track:first", events[1].uri)
    }

    @Test
    fun sameTrackUpdatesEmitNothing() {
        val classifier = TransitionClassifier()
        classifier.observe(first, 0)

        val events = classifier.observe(first.copy(positionMs = 40_000, paused = true), 40_000)

        assertTrue(events.isEmpty())
    }

    @Test
    fun eventForCurrentUsesEstimatedPosition() {
        val classifier = TransitionClassifier()
        classifier.observe(first.copy(positionMs = 10_000), 0)

        val event = classifier.eventForCurrent(EventKind.LIKE, 15_000)

        assertEquals(EventKind.LIKE, event?.kind)
        assertEquals(25_000L, event?.positionMs)
    }
}
