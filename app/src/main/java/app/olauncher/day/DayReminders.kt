package app.olauncher.day

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.olauncher.R
import app.olauncher.helper.WakeAlarm
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

object DayReminders {
    const val CHANNEL = "daily_prompts"
    const val TICK = "app.olauncher.DAY_PROMPT"
    const val OPEN = "moment"
    const val DATE = "date"
    private const val NOTIFICATION = 714
    private const val AT = "due"

    // DND can hide a heads-up notification. Surface the same built-in prompt
    // on a running timer without reading the notification shade or playing sound.
    data class InlinePrompt(val moment: Moment, val text: String, val expires: Instant)
    private var current: InlinePrompt? = null
    fun onTimer(): InlinePrompt? = current?.takeIf { Instant.now() < it.expires }

    fun available(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 26 ||
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)
    }

    // Only one pending alarm and one current notification. Recompute the next
    // local time after every delivery, time change, reboot, update or edit.
    fun schedule(context: Context) {
        val next = DaySettings(context).next()
        val intent = Intent(context, DayReceiver::class.java).setAction(TICK)
        if (next != null) intent.putExtra(OPEN, next.slot.moment.name).putExtra(AT, next.at.toInstant().toEpochMilli())
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (next == null) {
            context.getSystemService(AlarmManager::class.java).cancel(pending)
            dismiss(context)
        } else {
            WakeAlarm.schedule(context, next.at.toInstant().toEpochMilli(), pending)
        }
    }

    fun deliver(context: Context, intent: Intent, now: ZonedDateTime = ZonedDateTime.now()) {
        val settings = DaySettings(context)
        if (!settings.enabled) return
        val due = Instant.ofEpochMilli(intent.getLongExtra(AT, 0)).atZone(now.zone)
        val slot = settings.slots().firstOrNull { it.moment.name == intent.getStringExtra(OPEN) } ?: return
        val date = now.toLocalDate()
        if (!DayPlan.isDue(slot, due, now, settings.sent(date))) return
        val day = DayBook.get(context).day(date)
        val reset = day["reset"] == "1"
        val social = !reset && PracticePlan.social(date, day["scene"])
        if (post(context, slot.moment, date, reset, social)) {
            settings.markSent(slot.moment, date)
            val expires = minOf(now.plusMinutes(30), date.plusDays(1).atStartOfDay(now.zone))
            current = InlinePrompt(slot.moment, PracticePlan.prompt(slot.moment, social, reset), expires.toInstant())
        }
    }

    fun dismiss(context: Context) {
        current = null
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION)
    }

    fun open(context: Context, moment: Moment?, date: LocalDate) =
        DayActivity.intent(context).putExtra(OPEN, moment?.name).putExtra(DATE, date.toString())

    fun test(context: Context) = post(context, null, LocalDate.now(), false)

    private fun post(context: Context, moment: Moment?, date: LocalDate, reset: Boolean,
                     social: Boolean = false): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!available(context)) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Daily prompts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Planning, reflections and evening review"
                    lockscreenVisibility = NotificationCompat.VISIBILITY_SECRET
                }
            )
        }
        val tap = PendingIntent.getActivity(
            context, 0, open(context, moment, date), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = when {
            moment == null -> "Test reminder"
            moment == Moment.EVENING && reset -> "Evening synthesis"
            moment == Moment.EVENING && date.dayOfWeek == DayOfWeek.SUNDAY -> "Evening and weekly review"
            moment == Moment.MORNING && reset -> "Reset day"
            else -> PracticePlan.title(moment, social)
        }
        // Only built-in prompts can appear here. Never interpolate journal text.
        val text = if (moment == null) "Your launcher can send reminders. Tap to open Today."
            else PracticePlan.prompt(moment, social, reset)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_focus)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(tap)
            .setTimeoutAfter(Duration.ofHours(1).toMillis())
            .setAutoCancel(true)
            .build()
        return try {
            manager.notify(NOTIFICATION, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

class DayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            if (intent.action == DayReminders.TICK) DayReminders.deliver(context, intent)
        } finally {
            DayReminders.schedule(context)
        }
    }
}
