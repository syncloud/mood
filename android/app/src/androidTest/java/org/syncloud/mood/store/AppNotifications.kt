package org.syncloud.mood.store

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.StatusBarNotification

class AppNotifications(private val manager: NotificationManager) {

    fun foreground(channel: String): StatusBarNotification? =
        manager.activeNotifications.firstOrNull {
            it.notification.channelId == channel && it.notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0
        }
}
