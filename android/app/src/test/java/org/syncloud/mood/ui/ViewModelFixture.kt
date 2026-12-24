package org.syncloud.mood.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.syncloud.mood.events.EventQueue
import org.syncloud.mood.events.TransitionClassifier
import org.syncloud.mood.host.EngineHost
import org.syncloud.mood.host.EngineLauncher
import org.syncloud.mood.log.MemoryLog
import org.syncloud.mood.player.ConnectionTracker
import org.syncloud.mood.player.FakeConnector
import org.syncloud.mood.player.PlayerBridge
import org.syncloud.mood.refresh.RecordingScheduler
import org.syncloud.mood.settings.MemoryPreferences
import org.syncloud.mood.settings.SettingsStore
import org.syncloud.mood.setup.LoginCallback
import org.syncloud.mood.setup.ScriptedFinisher
import org.syncloud.mood.setup.SetupStore
import java.io.File

class ViewModelFixture(dir: File, launcher: EngineLauncher, scope: CoroutineScope) {

    private val clock: () -> Long = { 0L }
    private val log = MemoryLog()

    val settings = SettingsStore(MemoryPreferences())
    val setup = SetupStore(MemoryPreferences())
    val host = EngineHost(dir, launcher, { settings.current.clientId }, scope, Dispatchers.IO)
    val login = LoginCallback(ScriptedFinisher(), RecordingScheduler(), scope)
    val events = EventQueue(File(dir, "events.jsonl"), CAPACITY, Dispatchers.Unconfined, log) { }
    val bridge = PlayerBridge(FakeConnector(clock), settings, events, TransitionClassifier(), ConnectionTracker(clock), clock, scope, log)
    val scheduler = RecordingScheduler()
    val model = MainViewModel(bridge, settings, host, setup, login, scheduler)

    private companion object {
        const val CAPACITY = 100
    }
}
