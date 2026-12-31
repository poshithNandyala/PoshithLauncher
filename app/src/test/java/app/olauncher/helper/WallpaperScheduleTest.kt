package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

class WallpaperScheduleTest {
    private val start = LocalDate.of(2026, 12, 31)

    @Test fun introUsesLocalCalendarDaysAcrossTheYearBoundary() {
        assertEquals("0_0", WallpaperSchedule(start, "dark").feedKey(start))
        assertEquals("0_1", WallpaperSchedule(start.plusDays(1), "dark").feedKey(start))
        assertEquals("0_9", WallpaperSchedule(start.plusDays(9), "light").feedKey(start))
        assertEquals("1_10", WallpaperSchedule(start.plusDays(10), "light").feedKey(start))
    }

    @Test fun calendarKeysHandleLeapDaysAndClockCorrections() {
        assertEquals("2_29", WallpaperSchedule(LocalDate.of(2028, 2, 29), "light").feedKey(start))
        assertEquals("12_30", WallpaperSchedule(start.minusDays(1), "dark").feedKey(start))
    }

    @Test fun cacheIsValidForOneLocalDateAndTheme() {
        val slot = WallpaperSchedule(start, "light").slot
        assertEquals(slot, WallpaperSchedule(start, "light").slot)
        assertNotEquals(slot, WallpaperSchedule(start.plusDays(1), "light").slot)
        assertNotEquals(slot, WallpaperSchedule(start, "dark").slot)
    }
}
