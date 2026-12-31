package app.olauncher.day

import android.app.TimePickerDialog
import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.appcompat.app.AlertDialog
import app.olauncher.helper.DeepFocus
import app.olauncher.helper.WakeAlarm
import app.olauncher.helper.showToast
import java.time.LocalTime

internal fun DayActivity.reminders() = with(ui) {
    val allowed = DayReminders.available(this@reminders)
    val slots = settings.slots()
    val count = slots.count { it.enabled }
    val running = settings.enabled && allowed
    heading("Alerts", if (running) "$count alerts a day" else "Alerts off")
    note("Poshith Launcher sends these notifications itself. It uses your phone’s local time. Sound follows your notification and Do Not Disturb settings.")
    if (!settings.enabled) {
        action("Enable daily alerts", true) {
            if (allowed) enableReminders() else askNotifications()
        }
    } else {
        if (allowed) {
            settings.next()?.let {
                val next = it.at.toLocalDate()
                val day = book.day(next)
                val title = PracticePlan.title(it.slot.moment, day["reset"] != "1" && PracticePlan.social(next, day["scene"]))
                highlight("Next    ${next.label()}\n${it.slot.time.label()}    $title")
            } ?: note("All times are off. Choose a schedule below.")
        }
        action("Turn off daily alerts") {
            settings.enabled = false
            reschedule()
        }
    }
    if (!allowed) note("Allow notifications for this app and its Daily prompts channel in Android.")
    if (DeepFocus.isActive(this@reminders)) {
        note("Open Android settings after Deep Focus ends.")
    } else {
        if (Build.VERSION.SDK_INT >= 31 && !WakeAlarm.canBeExact(this@reminders)) {
            link("Allow precise timing", "Without Alarms & reminders access, Android may deliver alerts or end Deep Focus late.") {
                openSetting(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$packageName".toUri()))
            }
        }
        link("Notification settings", if (allowed) "Sound, vibration and visibility" else "Notifications are blocked") {
            if (Build.VERSION.SDK_INT >= 26) openSetting(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            else openSetting(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
        }
    }
    if (allowed) link("Send a test notification", "Replaces the current reminder") {
        if (!DayReminders.test(this@reminders)) showToast("Check notification permissions.")
    }
    section("Schedule")
    val active = Rhythm.entries.firstOrNull { r -> slots.all { r.includes(it.moment) == it.enabled } }
    link(active?.label ?: "Custom schedule", "Keep morning and evening with three or six reflections, or include every routine block.", "$count on") {
        AlertDialog.Builder(this@reminders).setTitle("Daily schedule")
            .setItems(Rhythm.entries.map { it.label }.toTypedArray()) { _, i ->
                settings.use(Rhythm.entries[i])
                reschedule()
            }.show()
    }
    section("Individual alerts")
    note("Tap a row to change its time or turn the alert on or off. An alert already delivered today resumes tomorrow.")
    slots.forEach { slot ->
        link("${slot.time.label()}    ${PracticePlan.title(slot.moment, social)}",
            PracticePlan.prompt(slot.moment, social, answers["reset"] == "1"), if (slot.enabled) "On" else "Off") {
            editSlot(slot)
        }
    }
}

private fun DayActivity.openSetting(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        showToast("Open Poshith Launcher in Android app settings.")
    }
}

private fun DayActivity.editSlot(slot: Slot) {
    AlertDialog.Builder(this)
        .setTitle(PracticePlan.title(slot.moment, social))
        .setMessage(PracticePlan.prompt(slot.moment, social, answers["reset"] == "1"))
        .setNeutralButton("Cancel", null)
        .setNegativeButton(if (slot.enabled) "Turn off" else "Turn on") { _, _ ->
            settings.toggle(slot)
            reschedule()
        }
        .setPositiveButton("Edit time") { _, _ ->
            TimePickerDialog(this, { _, h, m ->
                if (!settings.move(slot.moment, LocalTime.of(h, m))) {
                    showToast("That time already has a prompt. Choose another minute.")
                } else reschedule()
            }, slot.time.hour, slot.time.minute, DateFormat.is24HourFormat(this)).show()
        }.show()
}

private fun DayActivity.reschedule() {
    DayReminders.schedule(this)
    refresh()
}
