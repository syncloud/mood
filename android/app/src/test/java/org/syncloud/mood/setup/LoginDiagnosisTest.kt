package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginDiagnosisTest {

    @Test
    fun spotifyErrorsPointToTheirFix() {
        listOf(
            DiagnosisCase("redirect URI", "INVALID_CLIENT: Invalid redirect URI", SetupStep.CREATE_APP, "Redirect URIs"),
            DiagnosisCase("unknown client", "invalid: spotify oauth: HTTP 400 invalid_client: Invalid client", SetupStep.CLIENT_ID, "Client ID"),
            DiagnosisCase("owner without premium", "spotify /me/tracks: HTTP 403 Active premium subscription required for the owner of the app.", null, "Premium"),
            DiagnosisCase("account not allowed", "spotify /me/tracks: HTTP 403 Check settings on developer.spotify.com/dashboard, the user may not be registered.", null, "User Management"),
            DiagnosisCase("bare 403", "spotify /me: HTTP 403 Forbidden", null, "User Management"),
            DiagnosisCase("cancelled", "access_denied", null, "Agree"),
            DiagnosisCase("stale login", "invalid: unknown or expired state, start the login again", null, "Log in again"),
            DiagnosisCase("verifier", "invalid: spotify oauth: HTTP 400 invalid_grant: code_verifier was incorrect", null, "Log in again"),
            DiagnosisCase("anything else", "spotify oauth: dial tcp: i/o timeout", null, "Spotify said: spotify oauth: dial tcp: i/o timeout"),
        ).forEach { case ->
            val advice = LoginDiagnosis.of(case.error, SetupStep.CREATE_APP)
            assertEquals(case.name, case.step, advice.step)
            assertTrue("${case.name}: ${advice.text}", case.mentions in advice.text)
        }
    }

    @Test
    fun aReusedAppFixesRedirectsInItsSettings() {
        assertEquals(SetupStep.ANDROID_PACKAGE, LoginDiagnosis.of("Invalid redirect URI", SetupStep.ANDROID_PACKAGE).step)
    }

    @Test
    fun adviceAppearsOnlyWhenSomethingWentWrong() {
        val notRegistered = "spotify /me/tracks: HTTP 403 Check settings on developer.spotify.com/dashboard, the user may not be registered."

        assertNull(LoginDiagnosis.advise(loggedIn = false, loginError = "", lastError = "", redirectStep = SetupStep.CREATE_APP))
        assertNull(LoginDiagnosis.advise(loggedIn = true, loginError = "access_denied", lastError = "", redirectStep = SetupStep.CREATE_APP))
        assertNull(LoginDiagnosis.advise(loggedIn = true, loginError = "", lastError = "deezer: timeout", redirectStep = SetupStep.CREATE_APP))
        assertEquals(SetupStep.CLIENT_ID, LoginDiagnosis.advise(false, "invalid_client", "", SetupStep.CREATE_APP)?.step)
        assertTrue(LoginDiagnosis.advise(true, "", notRegistered, SetupStep.CREATE_APP)!!.text.contains("User Management"))
    }
}
