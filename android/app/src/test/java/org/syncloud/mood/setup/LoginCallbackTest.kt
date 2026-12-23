package org.syncloud.mood.setup

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.syncloud.mood.refresh.RecordingScheduler

@OptIn(ExperimentalCoroutinesApi::class)
class LoginCallbackTest {

    private val scheduler = RecordingScheduler()

    private fun TestScope.callback(finisher: LoginFinisher) = LoginCallback(finisher, scheduler, backgroundScope)

    @Test
    fun aGoodRedirectLogsInAndStartsARefresh() = runTest {
        val finisher = ScriptedFinisher()
        val login = callback(finisher)

        login.handle("syncloud-mood://login?code=abc&state=xyz")
        runCurrent()

        assertEquals(LoginOutcome(true), login.outcome.value)
        assertEquals(listOf("abc xyz"), finisher.calls)
        assertEquals(1, scheduler.now)
    }

    @Test
    fun queryValuesAreDecodedLikeAndroidDoes() = runTest {
        val finisher = ScriptedFinisher()
        val login = callback(finisher)

        login.handle("syncloud-mood://login?state=a%2Fb%3D&code=c+d#_=_")
        runCurrent()

        assertEquals(listOf("c+d a/b="), finisher.calls)
    }

    @Test
    fun brokenRedirectsFailWithoutAnExchange() = runTest {
        listOf(
            RedirectCase("no data", null, LoginOutcome(false, LoginCallback.NO_DATA)),
            RedirectCase("refused", "syncloud-mood://login?error=access_denied&state=s", LoginOutcome(false, "access_denied")),
            RedirectCase("no code", "syncloud-mood://login?state=s", LoginOutcome(false, LoginCallback.NO_CODE)),
            RedirectCase("no query", "syncloud-mood://login", LoginOutcome(false, LoginCallback.NO_CODE)),
            RedirectCase("bad escape", "syncloud-mood://login?code=c&state=%zz", LoginOutcome(false, LoginCallback.UNREADABLE)),
            RedirectCase("not a uri", "syncloud mood://login?code=c&state=s", LoginOutcome(false, LoginCallback.UNREADABLE)),
        ).forEach { case ->
            val finisher = ScriptedFinisher()
            val login = callback(finisher)

            login.handle(case.data)
            runCurrent()

            assertEquals(case.name, case.expected, login.outcome.value)
            assertEquals(case.name, emptyList<String>(), finisher.calls)
        }
        assertEquals(0, scheduler.now)
    }

    @Test
    fun aLoginSpotifyDidNotConfirmFails() = runTest {
        val login = callback(ScriptedFinisher(connected = false))

        login.handle("syncloud-mood://login?code=abc&state=xyz")
        runCurrent()

        assertEquals(LoginOutcome(false, LoginCallback.NOT_CONFIRMED), login.outcome.value)
        assertEquals(0, scheduler.now)
    }

    @Test
    fun aFailedExchangeCarriesItsMessage() = runTest {
        val login = callback(ScriptedFinisher(failure = IllegalStateException("invalid: unknown or expired state, start the login again")))

        login.handle("syncloud-mood://login?code=abc&state=xyz")
        runCurrent()

        assertEquals(LoginOutcome(false, "invalid: unknown or expired state, start the login again"), login.outcome.value)
    }

    @Test
    fun aRecreatedScreenWaitsForTheSameExchange() = runTest {
        val finisher = ScriptedFinisher(held = true)
        val login = callback(finisher)
        val redirect = "syncloud-mood://login?code=abc&state=xyz"

        login.handle(redirect)
        runCurrent()
        login.handle(redirect)
        runCurrent()
        assertNull(login.outcome.value)

        finisher.release()
        runCurrent()
        login.handle(redirect)
        runCurrent()

        assertEquals(LoginOutcome(true), login.outcome.value)
        assertEquals(listOf("abc xyz"), finisher.calls)
        assertEquals(1, scheduler.now)
    }

    @Test
    fun aNewRedirectReplacesAPendingOne() = runTest {
        val finisher = ScriptedFinisher(held = true)
        val login = callback(finisher)

        login.handle("syncloud-mood://login?code=one&state=s1")
        runCurrent()
        login.handle("syncloud-mood://login?code=two&state=s2")
        runCurrent()
        finisher.release()
        runCurrent()

        assertEquals(listOf("one s1", "two s2"), finisher.calls)
        assertEquals(LoginOutcome(true), login.outcome.value)
        assertEquals(1, scheduler.now)
    }

    @Test
    fun clearForgetsTheOutcome() = runTest {
        val login = callback(ScriptedFinisher())
        login.handle("syncloud-mood://login?error=access_denied")

        login.clear()

        assertNull(login.outcome.value)
    }
}
