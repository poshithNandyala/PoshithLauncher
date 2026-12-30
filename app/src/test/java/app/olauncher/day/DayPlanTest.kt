package app.olauncher.day

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class DayPlanTest {
    private val india = ZoneId.of("Asia/Kolkata")
    private val jan = LocalDate.of(2027, 1, 1)
    private val slots = Moment.entries.map { Slot(it, it.time, Rhythm.SIX.includes(it)) }

    @Test fun defaultTimesAndCadence() {
        assertEquals(listOf("07:30", "11:00", "13:30", "15:15", "17:00", "19:30", "21:00", "22:15"),
            slots.filter { it.enabled }.map { it.time.toString() })
        assertEquals(6, Moment.entries.count { it.isReflection })
        assertEquals(5, Moment.entries.count { Rhythm.THREE.includes(it) })
        assertEquals(Moment.entries.size, Moment.entries.count { Rhythm.ROUTINE.includes(it) })
        assertEquals(slots.size, slots.distinctBy { it.time }.size)
        assertEquals(6, DayPlan.score.size)
        assertEquals(5, DayPlan.journal.size)
        assertTrue(Moment.entries.filter { it.isReflection }.all { it.question(true) != it.question(false) })
    }

    @Test fun schedulesNextEnabledSlotAcrossYearAndMinuteBoundaries() {
        val now = jan.atTime(7, 30).atZone(india)
        assertEquals(Moment.MORNING, DayPlan.next(slots, now.minusSeconds(1))!!.slot.moment)
        assertEquals(Moment.CREATE, DayPlan.next(slots, now)!!.slot.moment)
        assertEquals(now, DayPlan.next(slots, now.minusHours(8))!!.at)
        assertNull(DayPlan.next(slots.map { it.copy(enabled = false) }, now))
    }

    @Test fun editsAndRepeatedDeliveriesCannotReplayTodaysPrompt() {
        val slot = slots.first()
        val at = jan.atTime(slot.time).atZone(india)
        val sent = setOf(slot.moment)
        assertTrue(DayPlan.isDue(slot, at, at.plusMinutes(23), emptySet()))
        assertFalse(DayPlan.isDue(slot, at, at, sent))
        assertFalse(DayPlan.isDue(slot, at, at.minusMinutes(1), emptySet()))
        assertFalse(DayPlan.isDue(slot.copy(enabled = false), at, at, emptySet()))
        assertFalse(DayPlan.isDue(slot.copy(time = LocalTime.NOON), at, at, emptySet()))
        assertFalse(DayPlan.isDue(slot, at, at.plusHours(1), emptySet()))
        assertFalse(DayPlan.isDue(slot, at, at.plusDays(1), emptySet()))
        assertEquals(at.plusDays(1), DayPlan.next(listOf(slot), at.minusHours(1), sent)!!.at)
    }

    @Test fun wallTimeSurvivesTravelSpringGapAndAutumnOverlap() {
        val ny = ZoneId.of("America/New_York")
        val before = ZonedDateTime.of(2027, 3, 13, 23, 30, 0, 0, ny)
        val next = DayPlan.next(slots, before)!!.at
        assertEquals(LocalTime.of(7, 30), next.toLocalTime())
        assertEquals(-4 * 3600, next.offset.totalSeconds)
        val gap = listOf(slots.first().copy(time = LocalTime.of(2, 30)))
        assertEquals(LocalTime.of(3, 30), DayPlan.next(gap, before)!!.at.toLocalTime())
        val overlap = ZonedDateTime.of(2027, 11, 7, 1, 30, 0, 0, ny)
        val slot = slots.first().copy(time = overlap.toLocalTime())
        assertFalse(DayPlan.isDue(slot, overlap.withLaterOffsetAtOverlap(), overlap.withLaterOffsetAtOverlap(), emptySet()))
        val moved = before.withZoneSameInstant(india)
        assertEquals(LocalTime.of(11, 0), DayPlan.next(slots, moved)!!.at.toLocalTime())
    }

    @Test fun dayAndMonthDataStaySeparate() {
        val yesterday = mapOf("next0" to "Call", "next1" to "Exercise", "score1" to "1", "talks" to "5")
        val today = mapOf("action1" to "Walk", "talks" to "2")
        assertEquals(listOf("Call", "Walk", ""), DayPlan.priorities(today, yesterday))
        assertEquals(1, DayPlan.scoreFor(yesterday))
        assertEquals(0, DayPlan.scoreFor(today))
        val rows = mapOf(jan.minusDays(1) to yesterday, jan to today)
        assertEquals(2, DayPlan.monthlyTotal(rows, YearMonth.from(jan), DayPlan.metrics.first()))
    }

    @Test fun sevenDaysAndReviewWeekCrossYearEnd() {
        val start = jan.minusDays(2)
        assertNull(DayPlan.experimentDay(null, jan))
        assertNull(DayPlan.experimentDay(start, start.minusDays(1)))
        assertEquals(0, DayPlan.experimentDay(start, start))
        assertEquals(6, DayPlan.experimentDay(start, start.plusDays(6)))
        assertNull(DayPlan.experimentDay(start, start.plusDays(7)))
        assertEquals(LocalDate.of(2026, 12, 28), DayPlan.weekStart(jan))
        assertEquals(LocalDate.of(2027, 1, 3), DayPlan.weekEnd(jan))
    }
}
