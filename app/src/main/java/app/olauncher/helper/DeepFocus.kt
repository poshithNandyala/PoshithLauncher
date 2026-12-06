package app.olauncher.helper

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import app.olauncher.data.Prefs
import app.olauncher.ui.FocusActivity

object DeepFocus {

    const val MAX_EXTRA_APPS = 5
    val DURATIONS = intArrayOf(15, 25, 30, 45, 60, 90, 120, 180, 240)
    val EXIT_HOLD_SECONDS = intArrayOf(60, 90, 120, 180, 300, 600)

    fun isActive(context: Context): Boolean = remainingMs(context) > 0

    fun remainingMs(context: Context): Long =
        (Prefs(context).focusEndTime - System.currentTimeMillis()).coerceAtLeast(0)

    fun start(context: Context, minutes: Int) {
        Prefs(context).focusEndTime = System.currentTimeMillis() + minutes * 60_000L
        FocusNotificationService.instance?.snoozeBlocked()
        open(context)
    }

    fun stop(context: Context) {
        Prefs(context).focusEndTime = 0L
    }

    fun open(context: Context) {
        context.startActivity(
            Intent(context, FocusActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        )
    }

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

    // ponytail: rebuilt per call; cheap (a few binder calls), cache if it shows up in profiling
    fun allowedPackages(context: Context): Set<String> {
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
