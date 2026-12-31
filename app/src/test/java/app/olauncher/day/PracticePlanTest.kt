package app.olauncher.day

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PracticePlanTest {
    private val january = LocalDate.of(2027, 1, 1)

    @Test fun januaryTransitionDoesNotRepeatEveryYear() {
        val firstFour = (0L..3L).map { january.plusDays(it) }
        assertTrue(firstFour.all { PracticePlan.social(it, null) })
        assertEquals(4, firstFour.map { PracticePlan.suggested(it, null, null) }.distinct().size)
        assertFalse(PracticePlan.social(january.minusDays(1), null))
        assertFalse(PracticePlan.social(january.plusYears(1), null))
        assertFalse(PracticePlan.social(january.plusDays(4), null))
        assertEquals("offer", PracticePlan.scene(january.plusDays(4), null).id)
        assertTrue(PracticePlan.suggested(january.plusDays(4), null, null).contains("group"))
        assertTrue(PracticePlan.suggested(january.plusDays(30), null, null).contains("Review"))
    }

    @Test fun userCanSwitchThemesAndKeepWorkAlertsOnOrdinaryThursdays() {
        assertFalse(PracticePlan.social(january, "income"))
        assertTrue(PracticePlan.social(january.plusDays(15), "hello"))
        val monday = LocalDate.of(2027, 2, 1)
        val week = (0L..6L).map { monday.plusDays(it) }
        assertTrue(week.none { PracticePlan.social(it, null) })
        assertEquals(7, week.map { PracticePlan.scene(it, null).id }.distinct().size)
        assertEquals(3, week.map { PracticePlan.cue(it) }.distinct().size)
        assertEquals(PracticePlan.scene(monday, null), PracticePlan.scene(monday, "unknown"))
        assertEquals(DayPlan.firstWeek[3], PracticePlan.suggested(monday, null, 3))
        assertEquals(8, stepMinutes.sum())
    }

    @Test fun resetWinsOverSpecialPromptsAndSixQuestionsStayDistinct() {
        val reflections = Moment.entries.filter { it.isReflection }
        assertEquals(6, reflections.map { PracticePlan.prompt(it, true, false) }.distinct().size)
        for (m in Moment.entries) {
            assertEquals(m.question(true), PracticePlan.prompt(m, true, true))
            if (m.isReflection) assertEquals(m.prompt, PracticePlan.prompt(m, false, false))
        }
        assertTrue(PracticePlan.prompt(Moment.CUSTOMER, true, false).contains("mutual"))
        assertEquals("Customer check", PracticePlan.title(Moment.CUSTOMER, false))
    }

    @Test fun photoSamplingStartsAtOneAndBoundsBothOrientations() {
        assertEquals(1, photoSampleSize(600, 800))
        assertEquals(2, photoSampleSize(720, 1520))
        assertEquals(8, photoSampleSize(6000, 4000))
    }

    @Test fun threeCommitmentsMapToExistingSixItemData() {
        assertEquals(listOf(0, 3, 4), PracticePlan.commitments)
        val rows = PracticePlan.commitments.associate { "score$it" to "1" }
        assertEquals(3, DayPlan.scoreFor(rows))
        assertEquals(4, DayPlan.scoreFor(rows + ("score2" to "1")))
    }

    @Test fun paidWorkAndEffortAreSeparateCounters() {
        val rows = mapOf(january to mapOf("offers" to "2", "talks" to "4", "buyers" to "1"),
            january.minusDays(1) to mapOf("offers" to "3"), january.plusDays(2) to mapOf("offers" to "1"))
        val totals = DayPlan.metrics.associate { it.key to DayPlan.monthlyTotal(rows, YearMonth.from(january), it) }
        assertEquals(3, totals["offers"])
        assertEquals(1, totals["buyers"])
        assertEquals(0, totals["pilots"])
        assertEquals(4, totals["talks"])
        assertEquals(DayPlan.metrics.size, totals.size)
    }

    @Test fun moneyCalculationExcludesExperimentBudgetAndBlankFields() {
        assertNull(monthlyEstimate(emptyMap()))
        assertEquals(20500L, monthlyEstimate(mapOf("keep.cost.living" to "20000",
            "keep.cost.travel" to "500", "keep.cost.family" to "",
            "keep.cost.experiment" to "4000", "keep.cost.buffer" to "-12")))
        assertEquals(4999999999995L, monthlyEstimate(expenses.associate { "keep.cost.${it.first}" to "999999999999" }))
    }
}
