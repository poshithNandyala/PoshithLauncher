package app.olauncher.helper

import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

// During deep focus, notifications from apps that are not allowed are snoozed until the timer ends,
// so they disappear from the shade and come back afterwards instead of being lost.
class FocusNotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        snoozeBlocked()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!DeepFocus.isActive(this)) return
        snoozeIfBlocked(sbn, DeepFocus.allowedPackages(this))
    }

    fun snoozeBlocked() {
        if (!DeepFocus.isActive(this)) return
        val allowed = DeepFocus.allowedPackages(this)
        try {
            activeNotifications?.forEach { snoozeIfBlocked(it, allowed) }
        } catch (_: Exception) {
        }
    }

    private fun snoozeIfBlocked(sbn: StatusBarNotification, allowed: Set<String>) {
        // Ongoing ones (music, navigation, downloads) can't be dismissed anyway
        if (sbn.isOngoing || DeepFocus.isAllowed(this, sbn.packageName, allowed)) return
        try {
            val remaining = DeepFocus.remainingMs(this)
            if (remaining <= 0) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) snoozeNotification(sbn.key, remaining)
            else cancelNotification(sbn.key)
        } catch (_: Exception) {
        }
    }

    companion object {
        @Volatile
        var instance: FocusNotificationService? = null
    }
}
