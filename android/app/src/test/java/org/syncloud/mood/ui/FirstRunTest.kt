package org.syncloud.mood.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.EngineStatus
import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus

class FirstRunTest {

    private val ready = HostStatus(HostStage.READY)
    private val loggedIn = EngineStatus(spotifyConnected = true)

    @Test
    fun thePanelShowsUntilTheFirstRunHasFinished() {
        listOf(
            FirstRunCase("a running first run explains itself", ready, loggedIn.copy(running = true, activity = Activity("analysis", 12, 300)), FirstRun.RUNNING),
            FirstRunCase("a run that has just been claimed counts as running", ready, loggedIn.copy(running = true), FirstRun.RUNNING),
            FirstRunCase("cube warming counts as running", ready, loggedIn.copy(activity = Activity("pool")), FirstRun.RUNNING),
            FirstRunCase("a failed first run says so", ready, loggedIn.copy(lastError = "read spotify library: timeout"), FirstRun.FAILED),
            FirstRunCase("a retry after a failure shows progress again", ready, loggedIn.copy(running = true, lastError = "timeout", activity = Activity("library")), FirstRun.RUNNING),
            FirstRunCase("nothing run yet waits", ready, loggedIn, FirstRun.WAITING),
            FirstRunCase("songs from a finished run hide it", ready, loggedIn.copy(firstRunDone = true), FirstRun.NONE),
            FirstRunCase("a later refresh is not a first run", ready, loggedIn.copy(firstRunDone = true, running = true, activity = Activity("analysis", 1, 2)), FirstRun.NONE),
            FirstRunCase("a later failure is not a first run", ready, loggedIn.copy(firstRunDone = true, lastError = "timeout"), FirstRun.NONE),
        ).forEach { case ->
            assertEquals(case.name, case.expected, FirstRun.of(case.host, case.status))
        }
    }

    @Test
    fun otherCardsComeFirst() {
        listOf(
            FirstRunCase("status not known yet", ready, null, FirstRun.NONE),
            FirstRunCase("logged out asks to log in instead", ready, EngineStatus(spotifyConnected = false, running = true), FirstRun.NONE),
            FirstRunCase("engine still starting", HostStatus(HostStage.STARTING), loggedIn.copy(running = true), FirstRun.NONE),
            FirstRunCase("engine failed to start", HostStatus(HostStage.FAILED, "models"), loggedIn, FirstRun.NONE),
        ).forEach { case ->
            assertEquals(case.name, case.expected, FirstRun.of(case.host, case.status))
        }
    }
}
