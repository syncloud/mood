package org.syncloud.mood.setup

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SetupStore(private val prefs: SharedPreferences) {

    private val state = MutableStateFlow(SetupProgress())
    private val ready = MutableStateFlow(false)

    val progress: StateFlow<SetupProgress> = state.asStateFlow()
    val loaded: StateFlow<Boolean> = ready.asStateFlow()

    val current: SetupProgress
        get() = state.value

    fun load() {
        state.value = read()
        ready.value = true
    }

    fun save(value: SetupProgress) {
        prefs.edit()
            .putString(KEY_STEP, value.step.name)
            .putBoolean(KEY_REUSED_APP, value.reusedApp)
            .putBoolean(KEY_FINISHED, value.finished)
            .apply()
        state.value = value
    }

    private fun read(): SetupProgress = SetupProgress.restore(
        prefs.getString(KEY_STEP, null),
        prefs.getBoolean(KEY_REUSED_APP, false),
        prefs.getBoolean(KEY_FINISHED, false),
    )

    private companion object {
        const val KEY_STEP = "step"
        const val KEY_REUSED_APP = "reused_app"
        const val KEY_FINISHED = "finished"
    }
}
