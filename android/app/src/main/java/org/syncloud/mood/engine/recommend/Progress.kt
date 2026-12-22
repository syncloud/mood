package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class Progress {

    private val current = MutableStateFlow(Activity())

    val state: StateFlow<Activity> = current.asStateFlow()

    fun begin(phase: String, total: Int) {
        current.value = Activity(phase = phase, total = maxOf(total, 0))
    }

    fun step() {
        current.update { if (it.done < it.total) it.copy(done = it.done + 1) else it }
    }
}
