package org.syncloud.mood

import android.content.Context
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.work.WorkManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.syncloud.mood.analysis.AnalysisSpec
import org.syncloud.mood.analysis.IntraOpThreads
import org.syncloud.mood.analysis.ModelLoader
import org.syncloud.mood.analysis.Mp3Decoder
import org.syncloud.mood.analysis.OrtModelSessions
import org.syncloud.mood.analysis.PreviewAnalyzer
import org.syncloud.mood.engine.EngineFactory
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.events.EventQueue
import org.syncloud.mood.events.TransitionClassifier
import org.syncloud.mood.host.AndroidEngineLauncher
import org.syncloud.mood.host.AndroidLogSink
import org.syncloud.mood.host.EngineHost
import org.syncloud.mood.host.LogcatLog
import org.syncloud.mood.player.ConnectionTracker
import org.syncloud.mood.player.PlayerBridge
import org.syncloud.mood.player.RemoteConnector
import org.syncloud.mood.refresh.DailyRefresh
import org.syncloud.mood.refresh.RefreshJob
import org.syncloud.mood.refresh.RefreshScheduler
import org.syncloud.mood.refresh.Refresher
import org.syncloud.mood.refresh.WorkRefreshScheduler
import org.syncloud.mood.settings.SettingsStore
import org.syncloud.mood.setup.LoginCallback
import org.syncloud.mood.setup.LoginFinisher
import org.syncloud.mood.setup.SetupStore
import java.io.File
import java.time.Instant

object Graph {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val initialized = CompletableDeferred<Unit>()

    lateinit var log: EngineLog
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var setup: SetupStore
        private set
    lateinit var host: EngineHost
        private set
    lateinit var events: EventQueue
        private set
    lateinit var bridge: PlayerBridge
        private set
    lateinit var login: LoginCallback
        private set
    lateinit var refreshJob: RefreshJob
        private set
    lateinit var dailyRefresh: DailyRefresh
        private set
    lateinit var refreshScheduler: RefreshScheduler
        private set

    @Synchronized
    fun init(context: Context, config: Config, connector: RemoteConnector) {
        if (::settings.isInitialized) return
        val app = context.applicationContext
        val main = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val clock: () -> Long = System::currentTimeMillis
        val scheduler = WorkRefreshScheduler(WorkManager.getInstance(app))
        refreshScheduler = scheduler
        log = LogcatLog(AndroidLogSink())
        settings = SettingsStore(app.getSharedPreferences("settings", Context.MODE_PRIVATE))
        setup = SetupStore(app.getSharedPreferences("setup", Context.MODE_PRIVATE))
        val threads = IntraOpThreads.count(Runtime.getRuntime().availableProcessors(), AnalysisSpec.CONCURRENT_SONGS)
        val analyzer = PreviewAnalyzer(ModelLoader(threads, { path -> app.assets.open(path).use { it.readBytes() } }, OrtModelSessions()), Mp3Decoder())
        val engines = EngineFactory(config, AndroidSQLiteDriver(), analyzer, log, Instant::now)
        host = EngineHost(app.filesDir, AndroidEngineLauncher(analyzer, engines, scope), { settings.current.clientId }, scope, Dispatchers.IO)
        events = EventQueue(File(app.filesDir, "events.jsonl"), MAX_QUEUED_EVENTS, Dispatchers.IO, log) { batch ->
            host.await().recordEvents(batch.map { it.listenEvent() })
        }
        bridge = PlayerBridge(connector, settings, events, TransitionClassifier(), ConnectionTracker(clock), clock, main, log)
        login = LoginCallback(LoginFinisher { code, state -> host.await().finishLogin(code, state).spotifyConnected }, scheduler, main)
        refreshJob = RefreshJob({ host.await().status().spotifyConnected }, Refresher { host.await().refresh() }, log)
        dailyRefresh = DailyRefresh(host.status, scheduler)
        scope.launch(Dispatchers.IO) {
            settings.load()
            setup.load()
            host.start()
        }
        initialized.complete(Unit)
    }

    suspend fun ready() {
        initialized.await()
    }

    private const val MAX_QUEUED_EVENTS = 5_000
}
