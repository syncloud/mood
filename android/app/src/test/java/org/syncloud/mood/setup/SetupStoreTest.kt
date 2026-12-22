package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.settings.MemoryPreferences

class SetupStoreTest {

    private val prefs = MemoryPreferences()

    @Test
    fun nothingIsReadBeforeLoad() {
        prefs.values["step"] = "LOGIN"
        val store = SetupStore(prefs)

        assertEquals(0, prefs.reads)
        assertFalse(store.loaded.value)
        assertEquals(SetupProgress(), store.current)
    }

    @Test
    fun loadRestoresTheWizard() {
        prefs.values["step"] = "LOGIN"
        prefs.values["reused_app"] = true
        prefs.values["finished"] = true
        val store = SetupStore(prefs)

        store.load()

        assertTrue(store.loaded.value)
        assertEquals(SetupProgress(SetupStep.LOGIN, reusedApp = true, finished = true), store.progress.value)
    }

    @Test
    fun anUnknownStepStartsOver() {
        prefs.values["step"] = "SOMEWHERE"
        val store = SetupStore(prefs)

        store.load()

        assertEquals(SetupProgress(), store.current)
    }

    @Test
    fun savedProgressSurvivesARestart() {
        val store = SetupStore(prefs)
        store.load()
        val progress = SetupProgress(SetupStep.SPOTIFY_APP, reusedApp = true)

        store.save(progress)

        assertEquals(progress, store.current)
        val restarted = SetupStore(prefs)
        restarted.load()
        assertEquals(progress, restarted.current)
    }
}
