package org.syncloud.mood

import android.app.Application
import kotlinx.coroutines.launch
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.player.AppRemoteConnector

class MainApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Graph.init(this, Config(), AppRemoteConnector(this))
        Graph.scope.launch { Graph.dailyRefresh.sync() }
    }
}
