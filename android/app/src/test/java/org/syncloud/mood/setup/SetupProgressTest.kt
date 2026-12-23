package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupProgressTest {

    private val none = SetupFacts()
    private val all = SetupFacts(clientIdSaved = true, loggedIn = true, appConnected = true)

    @Test
    fun nextMovesForwardOnlyWhenTheStepIsDone() {
        listOf(
            TransitionCase("welcome", SetupProgress(SetupStep.WELCOME), none, SetupProgress(SetupStep.DEVELOPER)),
            TransitionCase("new developer app", SetupProgress(SetupStep.DEVELOPER, reusedApp = true), none, SetupProgress(SetupStep.CREATE_APP, reusedApp = false)),
            TransitionCase("app created", SetupProgress(SetupStep.CREATE_APP), none, SetupProgress(SetupStep.CLIENT_ID)),
            TransitionCase("client ID missing", SetupProgress(SetupStep.CLIENT_ID), none, SetupProgress(SetupStep.CLIENT_ID)),
            TransitionCase("client ID saved", SetupProgress(SetupStep.CLIENT_ID), SetupFacts(clientIdSaved = true), SetupProgress(SetupStep.ANDROID_PACKAGE)),
            TransitionCase("package added", SetupProgress(SetupStep.ANDROID_PACKAGE), none, SetupProgress(SetupStep.LOGIN)),
            TransitionCase("not logged in yet", SetupProgress(SetupStep.LOGIN), SetupFacts(clientIdSaved = true), SetupProgress(SetupStep.LOGIN)),
            TransitionCase("logged in", SetupProgress(SetupStep.LOGIN), SetupFacts(loggedIn = true), SetupProgress(SetupStep.SPOTIFY_APP)),
            TransitionCase("spotify app not connected", SetupProgress(SetupStep.SPOTIFY_APP), SetupFacts(loggedIn = true), SetupProgress(SetupStep.SPOTIFY_APP)),
            TransitionCase("spotify app connected", SetupProgress(SetupStep.SPOTIFY_APP), SetupFacts(appConnected = true), SetupProgress(SetupStep.CHOOSE_VIEW)),
            TransitionCase("view needs nothing", SetupProgress(SetupStep.CHOOSE_VIEW), none, SetupProgress(SetupStep.DONE)),
            TransitionCase("start finishes", SetupProgress(SetupStep.DONE), none, SetupProgress(SetupStep.DONE, finished = true)),
        ).forEach { case ->
            assertEquals(case.name, case.expected, case.from.next(case.facts))
        }
    }

    @Test
    fun backRetracesThePathTaken() {
        listOf(
            TransitionCase("welcome stays", SetupProgress(SetupStep.WELCOME), none, SetupProgress(SetupStep.WELCOME)),
            TransitionCase("client ID after creating", SetupProgress(SetupStep.CLIENT_ID), none, SetupProgress(SetupStep.CREATE_APP)),
            TransitionCase("client ID after reusing", SetupProgress(SetupStep.CLIENT_ID, reusedApp = true), none, SetupProgress(SetupStep.DEVELOPER, reusedApp = true)),
            TransitionCase("package", SetupProgress(SetupStep.ANDROID_PACKAGE), none, SetupProgress(SetupStep.CLIENT_ID)),
            TransitionCase("view", SetupProgress(SetupStep.CHOOSE_VIEW), none, SetupProgress(SetupStep.SPOTIFY_APP)),
            TransitionCase("done", SetupProgress(SetupStep.DONE), none, SetupProgress(SetupStep.CHOOSE_VIEW)),
            TransitionCase("done after reusing", SetupProgress(SetupStep.DONE, reusedApp = true), none, SetupProgress(SetupStep.CHOOSE_VIEW, reusedApp = true)),
        ).forEach { case ->
            assertEquals(case.name, case.expected, case.from.back())
        }
    }

    @Test
    fun reusingAnAppSkipsCreatingOne() {
        val reused = SetupProgress(SetupStep.DEVELOPER).reuseExistingApp()

        assertEquals(SetupProgress(SetupStep.CLIENT_ID, reusedApp = true), reused)
        assertEquals(SetupStep.ANDROID_PACKAGE, reused.redirectStep)
        assertEquals(SetupStep.CREATE_APP, SetupProgress(SetupStep.CLIENT_ID).redirectStep)
        assertEquals(SetupProgress(SetupStep.LOGIN), SetupProgress(SetupStep.LOGIN).reuseExistingApp())
    }

    @Test
    fun theSpotifyAppStepCanBeSkipped() {
        assertEquals(SetupProgress(SetupStep.CHOOSE_VIEW), SetupProgress(SetupStep.SPOTIFY_APP).skipSpotifyApp())
        assertEquals(SetupProgress(SetupStep.CHOOSE_VIEW, reusedApp = true), SetupProgress(SetupStep.SPOTIFY_APP, reusedApp = true).skipSpotifyApp())
        assertEquals(SetupProgress(SetupStep.LOGIN), SetupProgress(SetupStep.LOGIN).skipSpotifyApp())
        assertEquals(SetupProgress(SetupStep.CHOOSE_VIEW), SetupProgress(SetupStep.CHOOSE_VIEW).skipSpotifyApp())
    }

    @Test
    fun aWalkThroughVisitsEveryStepOnce() {
        val visited = generateSequence(SetupProgress()) { if (it.finished) null else it.next(all) }.map { it.step }.toList()

        assertEquals(SetupStep.entries + SetupStep.DONE, visited)
        assertEquals(9, SetupProgress.TOTAL)
    }

    @Test
    fun skippingTheSpotifyAppStillAsksForAView() {
        val visited = generateSequence(SetupProgress(SetupStep.SPOTIFY_APP).skipSpotifyApp()) { if (it.finished) null else it.next(none) }.map { it.step }.toList()

        assertEquals(listOf(SetupStep.CHOOSE_VIEW, SetupStep.DONE, SetupStep.DONE), visited)
    }

    @Test
    fun changingTheClientIdResumesAtTheAndroidPackage() {
        val done = SetupProgress(SetupStep.DONE, reusedApp = true, finished = true)

        assertEquals(SetupProgress(SetupStep.ANDROID_PACKAGE, reusedApp = true, finished = false), done.afterClientIdChange())
        assertEquals(SetupProgress(SetupStep.LOGIN, reusedApp = true, finished = false), done.goTo(SetupStep.LOGIN))
        assertEquals(SetupProgress(), done.restart())
    }

    @Test
    fun resumesWhereTheUserLeft() {
        assertEquals(SetupProgress(SetupStep.LOGIN, reusedApp = true), SetupProgress.restore("LOGIN", reusedApp = true, finished = false))
        assertEquals(SetupProgress(SetupStep.WELCOME), SetupProgress.restore(null, reusedApp = false, finished = false))
        assertEquals(SetupProgress(SetupStep.WELCOME), SetupProgress.restore("IMPORT", reusedApp = false, finished = false))
        assertTrue(SetupProgress.restore("DONE", reusedApp = false, finished = true).finished)
        assertEquals(SetupProgress(SetupStep.CHOOSE_VIEW), SetupProgress.restore("CHOOSE_VIEW", reusedApp = false, finished = false))
    }

    @Test
    fun numbersAndBack() {
        assertEquals(1, SetupProgress(SetupStep.WELCOME).number)
        assertEquals(7, SetupProgress(SetupStep.SPOTIFY_APP).number)
        assertEquals(8, SetupProgress(SetupStep.CHOOSE_VIEW).number)
        assertEquals(9, SetupProgress(SetupStep.DONE).number)
        assertEquals(SetupProgress.TOTAL, SetupProgress(SetupStep.DONE).number)
        assertTrue(SetupProgress(SetupStep.CHOOSE_VIEW).canGoBack)
        assertTrue(SetupProgress(SetupStep.CHOOSE_VIEW).canAdvance(none))
        assertFalse(SetupProgress(SetupStep.WELCOME).canGoBack)
        assertTrue(SetupProgress(SetupStep.DEVELOPER).canGoBack)
    }
}
