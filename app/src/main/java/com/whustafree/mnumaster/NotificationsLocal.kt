package com.whustafree.mnumaster

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap

/** Cuenta y conserva en memoria las notificaciones activas. Ningún dato sale del dispositivo. */
internal object NotificationBadges {
    val counts: SnapshotStateMap<String, Int> = mutableStateMapOf()
    val previews: SnapshotStateMap<String, List<String>> = mutableStateMapOf()
}

class MnuNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        update(activeNotifications)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        update(activeNotifications)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        update(activeNotifications)
    }

    private fun update(list: Array<StatusBarNotification>?) {
        val grouped = list?.groupingBy { it.packageName }?.eachCount().orEmpty()
        val previews = list?.groupBy { it.packageName }
            ?.mapValues { (_, items) ->
                items.mapNotNull { sbn ->
                    val extras = sbn.notification.extras
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    listOfNotNull(title, text).joinToString(": ").take(90).ifBlank { null }
                }.take(4)
            }.orEmpty()
        NotificationBadges.counts.clear()
        NotificationBadges.counts.putAll(grouped)
        NotificationBadges.previews.clear()
        NotificationBadges.previews.putAll(previews)
    }
}
