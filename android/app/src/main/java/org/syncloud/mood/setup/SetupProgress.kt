package org.syncloud.mood.setup

data class SetupProgress(
    val step: SetupStep = SetupStep.WELCOME,
    val reusedApp: Boolean = false,
    val finished: Boolean = false,
) {

    val number: Int
        get() = step.ordinal + 1

    val canGoBack: Boolean
        get() = step != SetupStep.WELCOME

    val redirectStep: SetupStep
        get() = if (reusedApp) SetupStep.ANDROID_PACKAGE else SetupStep.CREATE_APP

    fun canAdvance(facts: SetupFacts): Boolean = when (step) {
        SetupStep.CLIENT_ID -> facts.clientIdSaved
        SetupStep.LOGIN -> facts.loggedIn
        SetupStep.SPOTIFY_APP -> facts.appConnected
        else -> true
    }

    fun next(facts: SetupFacts): SetupProgress = when {
        !canAdvance(facts) -> this
        step == SetupStep.DONE -> copy(finished = true)
        step == SetupStep.DEVELOPER -> copy(step = SetupStep.CREATE_APP, reusedApp = false)
        else -> copy(step = SetupStep.entries[step.ordinal + 1])
    }

    fun back(): SetupProgress = when (step) {
        SetupStep.WELCOME -> this
        SetupStep.CLIENT_ID -> copy(step = if (reusedApp) SetupStep.DEVELOPER else SetupStep.CREATE_APP)
        else -> copy(step = SetupStep.entries[step.ordinal - 1])
    }

    fun reuseExistingApp(): SetupProgress =
        if (step == SetupStep.DEVELOPER) copy(step = SetupStep.CLIENT_ID, reusedApp = true) else this

    fun skipSpotifyApp(): SetupProgress =
        if (step == SetupStep.SPOTIFY_APP) copy(step = SetupStep.CHOOSE_VIEW) else this

    fun goTo(target: SetupStep): SetupProgress = copy(step = target, finished = false)

    fun afterClientIdChange(): SetupProgress = copy(step = SetupStep.ANDROID_PACKAGE, finished = false)

    fun restart(): SetupProgress = SetupProgress()

    companion object {
        val TOTAL: Int = SetupStep.entries.size

        fun restore(step: String?, reusedApp: Boolean, finished: Boolean): SetupProgress =
            SetupProgress(SetupStep.entries.firstOrNull { it.name == step } ?: SetupStep.WELCOME, reusedApp, finished)
    }
}
