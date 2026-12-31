package app.olauncher.helper

import java.time.LocalDate

internal data class WallpaperSchedule(val date: LocalDate, val type: String) {
    val slot get() = "$date:$type"

    // The feed has ten introductory images followed by month_day entries.
    fun feedKey(firstOpen: LocalDate): String {
        val day = date.toEpochDay() - firstOpen.toEpochDay()
        return if (day in 0L..9L) "0_$day" else "${date.monthValue}_${date.dayOfMonth}"
    }
}
