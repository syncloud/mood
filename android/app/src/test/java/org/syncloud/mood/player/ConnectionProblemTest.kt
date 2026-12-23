package org.syncloud.mood.player

import com.spotify.android.appremote.api.error.AuthenticationFailedException
import com.spotify.android.appremote.api.error.CouldNotFindSpotifyApp
import com.spotify.android.appremote.api.error.NotLoggedInException
import com.spotify.android.appremote.api.error.SpotifyConnectionTerminatedException
import com.spotify.android.appremote.api.error.SpotifyDisconnectedException
import com.spotify.android.appremote.api.error.SpotifyRemoteServiceException
import com.spotify.android.appremote.api.error.UserNotAuthorizedException
import com.spotify.protocol.error.SpotifyAppRemoteException
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionProblemTest {

    @Test
    fun appRemoteErrorsMapToProblems() {
        listOf(
            ProblemCase("no Spotify app", CouldNotFindSpotifyApp(), ConnectionProblem.NOT_INSTALLED),
            ProblemCase("logged out of Spotify", NotLoggedInException("not logged in", null), ConnectionProblem.NOT_LOGGED_IN),
            ProblemCase("never approved", UserNotAuthorizedException("Explicit user authorization is required", null), ConnectionProblem.NOT_APPROVED),
            ProblemCase(
                "approval missing behind another error",
                SpotifyRemoteServiceException("remote", RuntimeException("Explicit user authorization is required.")),
                ConnectionProblem.NOT_APPROVED,
            ),
            ProblemCase("app rejected by Spotify", AuthenticationFailedException("client authentication failed", null), ConnectionProblem.APPROVAL_REJECTED),
            ProblemCase("Spotify went away", SpotifyConnectionTerminatedException(), ConnectionProblem.LOST),
            ProblemCase("Spotify disconnected", SpotifyDisconnectedException(), ConnectionProblem.LOST),
            ProblemCase("unknown App Remote error", SpotifyAppRemoteException("Result was not delivered on time."), ConnectionProblem.LOST),
            ProblemCase("plain runtime error", IllegalStateException("binder died"), ConnectionProblem.LOST),
        ).forEach { case ->
            assertEquals(case.name, case.expected, ConnectionProblem.of(case.error))
        }
    }

    @Test
    fun onlySetupAndAccountProblemsNeedTheUser() {
        val needUser = ConnectionProblem.entries.filter { it.needsUser }.toSet()
        assertEquals(
            setOf(
                ConnectionProblem.NO_CLIENT_ID,
                ConnectionProblem.NOT_INSTALLED,
                ConnectionProblem.NOT_LOGGED_IN,
                ConnectionProblem.NOT_APPROVED,
                ConnectionProblem.APPROVAL_CANCELLED,
                ConnectionProblem.APPROVAL_REJECTED,
            ),
            needUser,
        )
    }

    @Test
    fun retriesStopOnlyWhereOnlyTheUserCanHelp() {
        val retried = ConnectionProblem.entries.filter { it.retry }.toSet()
        assertEquals(
            setOf(
                ConnectionProblem.NOT_INSTALLED,
                ConnectionProblem.NOT_LOGGED_IN,
                ConnectionProblem.NO_ANSWER,
                ConnectionProblem.LOST,
            ),
            retried,
        )
    }
}
