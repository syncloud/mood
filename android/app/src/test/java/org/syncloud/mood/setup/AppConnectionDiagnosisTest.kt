package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.player.ConnectionProblem
import org.syncloud.mood.player.ConnectionTracker

class AppConnectionDiagnosisTest {

    @Test
    fun everyProblemPointsToItsFix() {
        val cases = listOf(
            AppProblemCase(ConnectionProblem.NO_CLIENT_ID, SetupStep.CLIENT_ID, "Client ID"),
            AppProblemCase(ConnectionProblem.NOT_INSTALLED, null, "Google Play"),
            AppProblemCase(ConnectionProblem.NOT_LOGGED_IN, null, "log in"),
            AppProblemCase(ConnectionProblem.NOT_APPROVED, null, "Agree"),
            AppProblemCase(ConnectionProblem.APPROVAL_CANCELLED, null, "Agree"),
            AppProblemCase(ConnectionProblem.APPROVAL_REJECTED, SetupStep.ANDROID_PACKAGE, "SHA1"),
            AppProblemCase(ConnectionProblem.NO_ANSWER, null, "Open Spotify once"),
            AppProblemCase(ConnectionProblem.LOST, null, "dropped"),
        )
        assertEquals(ConnectionProblem.entries.toSet(), cases.map { it.problem }.toSet())
        cases.forEach { case ->
            val advice = AppConnectionDiagnosis.of(case.problem)
            assertEquals(case.problem.name, case.step, advice.step)
            assertTrue("${case.problem}: ${advice.text}", case.mentions in advice.text)
        }
    }

    @Test
    fun aConnectionLostForAMinuteDoesNotBlameTheFingerprint() {
        var now = 0L
        val tracker = ConnectionTracker { now }
        tracker.connected()
        tracker.dropped(ConnectionTracker.LOST_MESSAGE)
        now = ConnectionTracker.PATIENCE_MS

        tracker.patienceOver()

        assertTrue(tracker.status.needsUser)
        assertNull(AppConnectionDiagnosis.of(tracker.status.problem!!).step)
    }
}
