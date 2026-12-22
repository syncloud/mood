package org.syncloud.mood.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(private val prefs: SharedPreferences) {

    private val state = MutableStateFlow(Settings(clientId = ""))
    private val ready = MutableStateFlow(false)

    val settings: StateFlow<Settings> = state.asStateFlow()
    val loaded: StateFlow<Boolean> = ready.asStateFlow()

    val current: Settings
        get() = state.value

    fun load() {
        state.value = read()
        ready.value = true
    }

    fun save(value: Settings) {
        prefs.edit()
            .putString(KEY_CLIENT_ID, value.clientId.trim())
            .putString(KEY_MAIN_VIEW, value.mainView.name)
            .apply()
        state.value = read()
    }

    private fun read(): Settings = Settings(
        clientId = prefs.getString(KEY_CLIENT_ID, null).orEmpty(),
        mainView = MainView.entries.firstOrNull { it.name == prefs.getString(KEY_MAIN_VIEW, null) } ?: MainView.CUBE,
    )

    private companion object {
        const val KEY_CLIENT_ID = "client_id"
        const val KEY_MAIN_VIEW = "main_view"
    }
}
