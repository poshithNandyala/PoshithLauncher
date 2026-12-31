package app.olauncher.day

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class DaySettings(context: Context) {
    private val prefs = context.getSharedPreferences("day_settings", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit { putBoolean("enabled", value) }

    var showCue: Boolean
        get() = prefs.getBoolean("homeCue", true)
        set(value) = prefs.edit { putBoolean("homeCue", value) }

    var experimentStart: LocalDate?
        get() = prefs.getString("experiment", null)?.let { LocalDate.parse(it) }
        set(value) = prefs.edit { putString("experiment", value?.toString()) }

    fun slots(): List<Slot> = Moment.entries.map {
        val minute = prefs.getInt("time.$it", it.time.toSecondOfDay() / 60)
        Slot(it, LocalTime.of(minute / 60, minute % 60), prefs.getBoolean("on.$it", Rhythm.SIX.includes(it)))
    }.sortedBy { it.time }

    fun use(rhythm: Rhythm) = prefs.edit {
        Moment.entries.forEach { putBoolean("on.$it", rhythm.includes(it)) }
    }

    fun toggle(slot: Slot) = prefs.edit { putBoolean("on.${slot.moment}", !slot.enabled) }

    fun move(moment: Moment, time: LocalTime): Boolean {
        if (slots().any { it.moment != moment && it.time == time }) return false
        prefs.edit { putInt("time.$moment", time.toSecondOfDay() / 60) }
        return true
    }

    fun sent(date: LocalDate) = Moment.entries.filterTo(mutableSetOf()) {
        prefs.getString("sent.$it", null) == date.toString()
    }

    fun markSent(moment: Moment, date: LocalDate) =
        prefs.edit { putString("sent.$moment", date.toString()) }

    fun next(now: ZonedDateTime = ZonedDateTime.now()) =
        if (enabled) DayPlan.next(slots(), now, sent(now.toLocalDate())) else null
}
