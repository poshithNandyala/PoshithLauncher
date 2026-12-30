package app.olauncher.helper

import android.app.Notification
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.olauncher.data.Prefs

// During deep focus, notifications from apps that are not allowed are snoozed until the timer ends,
// so they disappear from the shade and come back afterwards instead of being lost.
// DND (set by DeepFocus) keeps everything silent; allowed apps get their sound back from here.
class FocusNotificationService : NotificationListenerService() {

    private var lastAlertAt = 0L

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        // Session ran out while nothing of ours was alive: clean up DND
        if (!DeepFocus.isActive(this) && Prefs(this).focusDndOn) DeepFocus.stop(this)
        snoozeBlocked()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!DeepFocus.isActive(this)) return
        val allowed = DeepFocus.allowedPackages(this)
        if (!snoozeIfBlocked(sbn, allowed)) alertIfChosen(sbn)
    }

    fun snoozeBlocked() {
        if (!DeepFocus.isActive(this)) return
        val allowed = DeepFocus.allowedPackages(this)
        try {
            activeNotifications?.forEach { snoozeIfBlocked(it, allowed) }
        } catch (_: Exception) {
        }
    }

    // Returns true if the notification was removed
    private fun snoozeIfBlocked(sbn: StatusBarNotification, allowed: Set<String>): Boolean {
        // Ongoing ones (music, navigation, downloads) can't be dismissed anyway
        if (sbn.isOngoing || DeepFocus.isAllowed(this, sbn.packageName, allowed)) return false
        try {
            val remaining = DeepFocus.remainingMs(this)
            if (remaining <= 0) return false
            // Android 7 has no snooze API. Keep the notification rather than losing it.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            snoozeNotification(sbn.key, remaining)
            return true
        } catch (_: Exception) {
            return false
        }
    }

    // DND mutes Messages and the user's chosen apps too, so ring/vibrate for them here.
    // Calls are not touched: DND lets them ring by itself.
    private fun alertIfChosen(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg == packageName || !Prefs(this).focusDndOn) return
        if (pkg != DeepFocus.defaultSms(this) && pkg !in Prefs(this).focusApps) return
        val n = sbn.notification
        if (sbn.isOngoing || n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAlertAt < 3000) return
        lastAlertAt = now
        try {
            val mode = getSystemService(AudioManager::class.java)?.ringerMode ?: return
            if (mode == AudioManager.RINGER_MODE_NORMAL)
                RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.apply {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM) // DND would mute USAGE_NOTIFICATION
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    play()
                }
            if (mode != AudioManager.RINGER_MODE_SILENT) {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Vibrator::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    vibrator?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
                else @Suppress("DEPRECATION") vibrator?.vibrate(250)
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        @Volatile
        var instance: FocusNotificationService? = null
    }
}
