package org.syncloud.mood.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstRunTextTest {

    @Test
    fun aRunningFirstRunSaysWhatHappensAndThatTheAppCanBeLeft() {
        assertEquals("Getting to know your music", FirstRunText.title(FirstRun.RUNNING))
        assertEquals(
            "The first run learns your taste from your liked songs and finds new songs like them, listening to a 30-second preview of each on this phone.",
            FirstRunText.body(FirstRun.RUNNING, ""),
        )
        assertEquals(
            listOf(
                "Liked songs become playable as they are analysed, new songs once the run is done.",
                "It takes a while, and you can leave the app: it carries on in the background.",
            ),
            FirstRunText.notes(FirstRun.RUNNING),
        )
        assertEquals("", FirstRunText.action(FirstRun.RUNNING))
    }

    @Test
    fun aFailedFirstRunGivesTheReasonAndARetry() {
        val error = "read spotify library: Unable to resolve host \"api.spotify.com\""

        assertEquals("The first run stopped", FirstRunText.title(FirstRun.FAILED))
        assertEquals(
            "The phone couldn't reach the internet. It tries again by itself later, or you can try now.",
            FirstRunText.body(FirstRun.FAILED, error),
        )
        assertEquals("Try again", FirstRunText.action(FirstRun.FAILED))
        assertEquals("Details: $error", FirstRunText.more(FirstRun.FAILED, error).last())
        assertTrue(FirstRunText.notes(FirstRun.FAILED).isEmpty())
    }

    @Test
    fun aFirstRunNotStartedYetOffersToStart() {
        assertEquals("Waiting to start", FirstRunText.title(FirstRun.WAITING))
        assertTrue(FirstRunText.body(FirstRun.WAITING, "").endsWith("on this phone. It hasn't started yet."))
        assertEquals("Start now", FirstRunText.action(FirstRun.WAITING))
    }

    @Test
    fun moreExplainsWiFiAndLaterRefreshes() {
        listOf(FirstRun.RUNNING, FirstRun.WAITING, FirstRun.FAILED).forEach { firstRun ->
            val more = FirstRunText.more(firstRun, "boom")
            assertTrue("$firstRun $more", more.any { it.contains("Wi-Fi with the phone charging") })
            assertTrue("$firstRun $more", more.any { it.contains("once a day") })
        }
    }

    @Test
    fun noPanelHasNoWords() {
        assertEquals("", FirstRunText.title(FirstRun.NONE))
        assertEquals("", FirstRunText.body(FirstRun.NONE, "boom"))
        assertTrue(FirstRunText.notes(FirstRun.NONE).isEmpty())
        assertTrue(FirstRunText.more(FirstRun.NONE, "boom").isEmpty())
        assertEquals("", FirstRunText.action(FirstRun.NONE))
    }

    @Test
    fun theSheetNamesTheRun() {
        assertEquals("First run", ProgressText.heading(firstRunDone = false))
        assertEquals("Refreshing your music", ProgressText.heading(firstRunDone = true))
    }
}
