package org.syncloud.mood.player

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.syncloud.mood.Graph

class BridgeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notifications: BridgeNotifications

    override fun onCreate() {
        super.onCreate()
        val bridge = Graph.bridge
        notifications = BridgeNotifications(this, NotificationManagerCompat.from(this))
        notifications.createChannel()
        ServiceCompat.startForeground(
            this,
            BridgeNotifications.NOTIFICATION_ID,
            notifications.build(bridge.player.value, bridge.cover.value, bridge.connection.value),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
        )
        bridge.start()
        scope.launch {
            combine(
                bridge.player.map { it.copy(positionMs = 0, updatedAtMs = 0) }.distinctUntilChanged(),
                bridge.cover,
                bridge.connection,
            ) { player, cover, connection -> notifications.build(player, cover, connection) }
                .collect { notifications.notify(it) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val bridge = Graph.bridge
        when (intent?.action) {
            ACTION_LIKE -> bridge.toggleLike()
            ACTION_DISLIKE -> bridge.dislike()
            ACTION_NEXT -> bridge.next()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        Graph.bridge.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_LIKE = "org.syncloud.mood.action.LIKE"
        const val ACTION_DISLIKE = "org.syncloud.mood.action.DISLIKE"
        const val ACTION_NEXT = "org.syncloud.mood.action.NEXT"
    }
}
