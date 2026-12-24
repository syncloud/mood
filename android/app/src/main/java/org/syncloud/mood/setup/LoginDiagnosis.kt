package org.syncloud.mood.setup

object LoginDiagnosis {

    fun advise(loggedIn: Boolean, loginError: String, lastError: String, redirectStep: SetupStep): SetupAdvice? = when {
        !loggedIn && loginError.isNotBlank() -> of(loginError, redirectStep)
        loggedIn && blocksAccount(lastError) -> of(lastError, redirectStep)
        else -> null
    }

    fun of(error: String, redirectStep: SetupStep): SetupAdvice {
        val text = error.lowercase()
        return when {
            "redirect" in text -> SetupAdvice(
                "Spotify rejected the redirect address. Add both Redirect URIs to your app and Save.",
                redirectStep,
            )
            "invalid_client" in text || "invalid client" in text -> SetupAdvice(
                "Spotify doesn't know this Client ID. Copy it again.",
                SetupStep.CLIENT_ID,
            )
            "premium" in text -> SetupAdvice(
                "The app's owner needs Spotify Premium.",
            )
            "registered" in text || "http 403" in text -> SetupAdvice(
                "This account doesn't own the app. Log in as the owner, or add this account under User Management.",
            )
            "access_denied" in text -> SetupAdvice("Login cancelled. Log in again and press Agree.")
            "invalid_grant" in text || "expired state" in text || "code_verifier" in text -> SetupAdvice(
                "The login expired. Log in again.",
            )
            else -> SetupAdvice("Spotify said: $error")
        }
    }

    private fun blocksAccount(error: String): Boolean {
        val text = error.lowercase()
        return "registered" in text || "premium" in text || "http 403" in text
    }
}
