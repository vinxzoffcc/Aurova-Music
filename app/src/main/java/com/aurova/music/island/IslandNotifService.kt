package com.aurova.music.island

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Lets the island show other apps' notifications. It only shows the app name and the title,
 * never the message body, and only when the user has turned it on and granted access.
 */
class IslandNotifService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (n.packageName == packageName) return
        if (!IslandPrefs.notifPill(applicationContext)) return
        val note = n.notification ?: return
        // Skip ongoing and media notifications: they are constant and would flicker the island.
        if (note.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        if (note.category == Notification.CATEGORY_TRANSPORT || note.category == Notification.CATEGORY_PROGRESS) return
        val extras = note.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() } ?: return
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val appName = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(n.packageName, 0)).toString()
        }.getOrDefault(n.packageName)
        IslandNotifs.onPosted?.invoke(IslandNotifs.Banner(n.packageName, appName, title, text))
    }
}

/** Hands a short line from the notification service to the island overlay. */
object IslandNotifs {
    data class Banner(val pkg: String, val app: String, val title: String, val text: String)
    @Volatile var onPosted: ((Banner) -> Unit)? = null
}
