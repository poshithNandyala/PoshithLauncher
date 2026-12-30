package app.olauncher.helper

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build

object WakeAlarm {
    fun canBeExact(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun schedule(context: Context, at: Long, intent: PendingIntent) {
        val manager = context.getSystemService(AlarmManager::class.java)
        if (canBeExact(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
                return
            } catch (_: SecurityException) {
                // Special access can change between checking and scheduling.
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    }
}
