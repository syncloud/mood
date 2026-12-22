package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CompletableDeferred

class Flight {
    val done = CompletableDeferred<Unit>()
}
