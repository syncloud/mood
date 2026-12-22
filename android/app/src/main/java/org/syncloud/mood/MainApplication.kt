package org.syncloud.mood

import android.app.Application
import kotlinx.coroutines.launch

class MainApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        Graph.scope.launch { Graph.dailyRefresh.sync() }
    }
}
