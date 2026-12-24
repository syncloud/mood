package org.syncloud.mood.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionTrackerTest {

    private var now = 0L
    private val tracker = ConnectionTracker { now }

    @Test
    fun reconnectsAtOnceThenBacksOff() {
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        val delays = mutableListOf(tracker.retryDelayMs)
        repeat(8) {
            tracker.connecting(byUser = false)
            tracker.failed(ConnectionProblem.LOST, "lost", byUser = false)
            delays += tracker.retryDelayMs
        }
        assertEquals(listOf(0L, 1_000L, 2_000L, 5_000L, 10_000L, 30_000L, 60_000L, 60_000L, 60_000L), delays)
    }

    @Test
    fun successResetsTheBackoff() {
        repeat(5) { tracker.failed(ConnectionProblem.NO_ANSWER, "no answer", byUser = false) }
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        assertEquals(0L, tracker.retryDelayMs)
        tracker.failed(ConnectionProblem.LOST, "lost", byUser = false)
        assertEquals(1_000L, tracker.retryDelayMs)
    }

    @Test
    fun comingBackToTheAppRetriesQuickly() {
        repeat(7) { tracker.failed(ConnectionProblem.LOST, "lost", byUser = false) }
        assertEquals(60_000L, tracker.retryDelayMs)
        tracker.hurry()
        assertEquals(0L, tracker.retryDelayMs)
        tracker.failed(ConnectionProblem.LOST, "lost", byUser = false)
        assertEquals(1_000L, tracker.retryDelayMs)
    }

    @Test
    fun briefOutagesStayQuiet() {
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        assertEquals(ConnectionState.FAILED, tracker.status.state)
        assertFalse(tracker.status.needsUser)
        tracker.connecting(byUser = false)
        assertEquals(ConnectionStatus(ConnectionState.CONNECTING), tracker.status)
        now = 30_000L
        tracker.failed(ConnectionProblem.NO_ANSWER, "no answer", byUser = false)
        assertFalse(tracker.status.needsUser)
        now = 59_999L
        tracker.patienceOver()
        tracker.failed(ConnectionProblem.LOST, "lost", byUser = false)
        assertFalse(tracker.status.needsUser)
        assertEquals(1L, tracker.patienceLeftMs())
    }

    @Test
    fun aMinuteOfFailuresAsksTheUser() {
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        tracker.connecting(byUser = false)
        now = 30_000L
        tracker.failed(ConnectionProblem.NO_ANSWER, "no answer", byUser = false)
        now = 45_000L
        assertEquals(15_000L, tracker.patienceLeftMs())
        tracker.connecting(byUser = false)
        now = 60_000L
        tracker.patienceOver()
        assertEquals(ConnectionStatus(ConnectionState.FAILED, "no answer", needsUser = true, problem = ConnectionProblem.NO_ANSWER), tracker.status)
        assertNull(tracker.patienceLeftMs())
    }

    @Test
    fun aConnectionLostForAMinuteKeepsItsProblem() {
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        assertEquals(ConnectionProblem.LOST, tracker.status.problem)
        now = 60_000L
        tracker.patienceOver()
        assertEquals(
            ConnectionStatus(ConnectionState.FAILED, ConnectionTracker.LOST_MESSAGE, needsUser = true, problem = ConnectionProblem.LOST),
            tracker.status,
        )
    }

    @Test
    fun aFailureAfterAMinuteAsksTheUser() {
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        now = 61_000L
        tracker.failed(ConnectionProblem.LOST, "lost", byUser = false)
        assertTrue(tracker.status.needsUser)
    }

    @Test
    fun problemsOnlyTheUserCanFixAskAtOnce() {
        ConnectionProblem.entries.forEach { problem ->
            val fresh = ConnectionTracker { now }
            fresh.connecting(byUser = false)
            fresh.failed(problem, problem.name, byUser = false)
            assertEquals(problem.name, problem.needsUser, fresh.status.needsUser)
            assertEquals(problem.name, problem.state, fresh.status.state)
        }
    }

    @Test
    fun aFailedTapIsShown() {
        tracker.connecting(byUser = true)
        tracker.failed(ConnectionProblem.NO_ANSWER, "no answer", byUser = true)
        assertEquals(ConnectionStatus(ConnectionState.FAILED, "no answer", needsUser = true, problem = ConnectionProblem.NO_ANSWER), tracker.status)
    }

    @Test
    fun theRequestStaysUntilConnected() {
        tracker.failed(ConnectionProblem.NOT_LOGGED_IN, "log in", byUser = false)
        val asked = tracker.status
        tracker.connecting(byUser = false)
        assertEquals(asked, tracker.status)
        tracker.failed(ConnectionProblem.LOST, "lost", byUser = false)
        assertEquals(ConnectionStatus(ConnectionState.FAILED, "lost", needsUser = true, problem = ConnectionProblem.LOST), tracker.status)
        tracker.connected()
        assertEquals(ConnectionStatus(ConnectionState.CONNECTED), tracker.status)
        assertFalse(tracker.status.needsUser)
    }

    @Test
    fun aTapHidesTheRequestWhileItConnects() {
        tracker.failed(ConnectionProblem.NOT_LOGGED_IN, "log in", byUser = false)
        tracker.connecting(byUser = true)
        assertEquals(ConnectionStatus(ConnectionState.CONNECTING), tracker.status)
        assertFalse(tracker.status.needsUser)
    }

    @Test
    fun aTapStartsAFreshMinute() {
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        now = 50_000L
        tracker.connecting(byUser = true)
        assertEquals(60_000L, tracker.patienceLeftMs())
        now = 70_000L
        tracker.patienceOver()
        assertEquals(ConnectionStatus(ConnectionState.CONNECTING), tracker.status)
    }

    @Test
    fun missingApprovalAsksToConnect() {
        tracker.connecting(byUser = false)
        tracker.failed(ConnectionProblem.NOT_APPROVED, "not approved", byUser = false)
        assertEquals(ConnectionStatus(ConnectionState.DISCONNECTED, "not approved", needsUser = true, problem = ConnectionProblem.NOT_APPROVED), tracker.status)
    }

    @Test
    fun nothingTryingAsksToConnect() {
        assertTrue(tracker.status.needsUser)
        tracker.connected()
        tracker.disconnected()
        assertEquals(ConnectionState.DISCONNECTED, tracker.status.state)
        assertTrue(tracker.status.needsUser)
        assertNull(tracker.patienceLeftMs())
    }
}
