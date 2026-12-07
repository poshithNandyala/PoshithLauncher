package app.olauncher.helper

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.ui.FocusActivity

object DeepFocus {

    const val MAX_EXTRA_APPS = 5
    val DURATIONS = intArrayOf(15, 25, 30, 45, 60, 90, 120, 180, 240)
    val EXIT_HOLD_SECONDS = intArrayOf(60, 90, 120, 180, 300, 600)

    fun isActive(context: Context): Boolean = remainingMs(context) > 0

    fun remainingMs(context: Context): Long =
        (Prefs(context).focusEndTime - System.currentTimeMillis()).coerceAtLeast(0)

    // One entry point for every "start" button: returns the screen to show next — a permission screen
    // if something is missing, otherwise the focus timer (and the session has started)
    fun begin(context: Context, minutes: Int): Intent {
        if (!accessibilityReady(context)) {
            context.showToast(context.getString(R.string.focus_need_accessibility), Toast.LENGTH_LONG)
            return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!notificationAccessReady(context)) {
            context.showToast(context.getString(R.string.focus_need_notifications), Toast.LENGTH_LONG)
            return notificationAccessIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!isActive(context)) start(context, minutes)
        return focusIntent(context)
    }

    private fun start(context: Context, minutes: Int) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        Prefs(context).focusEndTime = end
        enableDnd(context)
        scheduleEnd(context, end)
        FocusNotificationService.instance?.snoozeBlocked()
            ?: NotificationListenerService.requestRebind(ComponentName(context, FocusNotificationService::class.java))
    }

    // Idempotent: called on early exit, on completion, and by the end alarm / boot receiver
    fun stop(context: Context) {
        Prefs(context).focusEndTime = 0L
        disableDnd(context)
        try {
            context.getSystemService(AlarmManager::class.java)?.cancel(endIntent(context))
        } catch (_: Exception) {
        }
    }

    // Do Not Disturb does the real silencing: blocked apps never ring, vibrate or pop up, even if the
    // listener is killed. Calls and alarms still ring; allowed apps are re-alerted by the listener.
    private fun enableDnd(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        val prefs = Prefs(context)
        try {
            if (!prefs.focusDndOn) {
                prefs.focusPrevFilter = nm.currentInterruptionFilter
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM)
                    prefs.focusPrevPolicy = nm.notificationPolicy.let {
                        "${it.priorityCategories},${it.priorityCallSenders},${it.priorityMessageSenders},${it.suppressedVisualEffects}"
                    }
            }
            var categories = NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
                    NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
            var effects = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS
                effects = NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
                        NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT or
                        NotificationManager.Policy.SUPPRESSED_EFFECT_LIGHTS or
                        NotificationManager.Policy.SUPPRESSED_EFFECT_AMBIENT
            }
            nm.notificationPolicy = NotificationManager.Policy(
                categories,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                effects
            )
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            prefs.focusDndOn = true
        } catch (_: Exception) {
        }
    }

    private fun disableDnd(context: Context) {
        val prefs = Prefs(context)
        if (!prefs.focusDndOn) return
        prefs.focusDndOn = false
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        try {
            prefs.focusPrevPolicy.split(",").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 4 }?.let {
                nm.notificationPolicy = NotificationManager.Policy(it[0], it[1], it[2], it[3])
            }
            val prev = prefs.focusPrevFilter
            nm.setInterruptionFilter(
                if (prev == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) NotificationManager.INTERRUPTION_FILTER_ALL else prev
            )
        } catch (_: Exception) {
        }
    }

    private fun endIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, FocusEndReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Turns DND off on time even if nothing of ours is on screen when the timer runs out
    fun scheduleEnd(context: Context, end: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms())
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, endIntent(context))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, endIntent(context))
        } catch (_: Exception) {
        }
    }

    fun focusIntent(context: Context): Intent = Intent(context, FocusActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)

    fun open(context: Context) = context.startActivity(focusIntent(context))

    fun defaultDialer(context: Context): String? = try {
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
    } catch (_: Exception) {
        null
    }

    fun defaultSms(context: Context): String? = try {
        Telephony.Sms.getDefaultSmsPackage(context)
    } catch (_: Exception) {
        null
    }

    // Packages that must keep working for the phone to stay usable: calls, keyboards, system dialogs
    private val SYSTEM_ALLOWED = setOf(
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.google.android.dialer",
    )
    private val SYSTEM_ALLOWED_PARTS = listOf("incallui", "telecom", "emergency", "permissioncontroller")

    private var cachedAllowed: Set<String> = emptySet()
    private var cachedAt = 0L

    // Cached 5s: the accessibility service asks on every window change
    fun allowedPackages(context: Context): Set<String> {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - cachedAt < 5000 && cachedAllowed.isNotEmpty()) return cachedAllowed
        cachedAllowed = buildAllowed(context)
        cachedAt = now
        return cachedAllowed
    }

    private fun buildAllowed(context: Context): Set<String> {
        val set = HashSet<String>(SYSTEM_ALLOWED)
        set += context.packageName
        defaultDialer(context)?.let { set += it }
        defaultSms(context)?.let { set += it }
        set += Prefs(context).focusApps
        try {
            context.getSystemService(InputMethodManager::class.java)
                ?.enabledInputMethodList?.forEach { set += it.packageName }
        } catch (_: Exception) {
        }
        return set
    }

    fun isAllowed(context: Context, pkg: String, allowed: Set<String> = allowedPackages(context)): Boolean =
        pkg in allowed || SYSTEM_ALLOWED_PARTS.any { pkg.contains(it) }

    fun accessibilityReady(context: Context) = isAccessServiceEnabled(context)

    fun notificationAccessReady(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(context, FocusNotificationService::class.java).flattenToString()
        return flat.split(":").any { it == me }
    }

    fun notificationAccessIntent(): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1)
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        else Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")

    fun formatRemaining(ms: Long): String {
        val total = (ms + 999) / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
}

// Fires when the timer ends (alarm) and after reboot, so DND never outlives a session
class FocusEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (DeepFocus.isActive(context)) DeepFocus.scheduleEnd(context, Prefs(context).focusEndTime)
        else DeepFocus.stop(context)
    }
}
