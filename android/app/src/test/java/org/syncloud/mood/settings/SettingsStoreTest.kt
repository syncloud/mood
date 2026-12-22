package org.syncloud.mood.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreTest {

    private val prefs = MemoryPreferences()

    @Test
    fun nothingIsReadBeforeLoad() {
        prefs.values["client_id"] = "abc"
        val store = SettingsStore(prefs)

        assertEquals(0, prefs.reads)
        assertFalse(store.loaded.value)
        assertEquals(Settings(clientId = ""), store.current)
    }

    @Test
    fun loadPublishesWhatWasSaved() {
        prefs.values["client_id"] = "abc"
        prefs.values["main_view"] = "CIRCLE"
        val store = SettingsStore(prefs)

        store.load()

        assertTrue(store.loaded.value)
        assertEquals(Settings("abc", MainView.CIRCLE), store.settings.value)
    }

    @Test
    fun anUnknownViewFallsBackToTheCube() {
        prefs.values["main_view"] = "SPHERE"
        val store = SettingsStore(prefs)

        store.load()

        assertEquals(Settings("", MainView.CUBE), store.current)
    }

    @Test
    fun savedSettingsAreTrimmedAndSurviveARestart() {
        val store = SettingsStore(prefs)
        store.load()

        store.save(Settings(" abc ", MainView.CIRCLE))

        assertEquals(Settings("abc", MainView.CIRCLE), store.current)
        val restarted = SettingsStore(prefs)
        restarted.load()
        assertEquals(Settings("abc", MainView.CIRCLE), restarted.current)
    }
}
