package org.syncloud.mood.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.syncloud.mood.events.Event
import org.syncloud.mood.events.EventQueue
import org.syncloud.mood.events.TransitionClassifier
import org.syncloud.mood.log.MemoryLog
import org.syncloud.mood.settings.MemoryPreferences
import org.syncloud.mood.settings.SettingsStore
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class BridgeFixture(scope: TestScope, dir: File) {

    val clock: () -> Long = { scope.testScheduler.currentTime }
    val connector = FakeConnector(clock)
    val log = MemoryLog()
    val delivered = mutableListOf<Event>()
    val settings = SettingsStore(MemoryPreferences())
    val events = EventQueue(File(dir, "events.jsonl"), CAPACITY, StandardTestDispatcher(scope.testScheduler), log) { delivered += it }
    val bridge = PlayerBridge(connector, settings, events, TransitionClassifier(), ConnectionTracker(clock), clock, scope.backgroundScope, log)

    private companion object {
        const val CAPACITY = 100
    }
}
