package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.TimeZone

class QuotesTest {

    @Test
    fun defaultQuoteChangesAtLocalMidnight() {
        val india = TimeZone.getTimeZone("Asia/Kolkata")
        val midnight = Instant.parse("2027-01-01T18:30:00Z").toEpochMilli()
        val first = Quotes.slot(midnight - 1, india, 24)
        assertEquals(first + 1, Quotes.slot(midnight, india, 24))
        assertEquals(first + 1, Quotes.slot(midnight + 86_399_999, india, 24))
    }

    @Test
    fun twelveHourQuotesChangeAtNoonToo() {
        val india = TimeZone.getTimeZone("Asia/Kolkata")
        val noon = Instant.parse("2027-01-01T06:30:00Z").toEpochMilli()
        assertEquals(Quotes.slot(noon - 1, india, 12) + 1, Quotes.slot(noon, india, 12))
        assertEquals(Quotes.slot(noon - 1, india, 24), Quotes.slot(noon, india, 24))
    }

    @Test
    fun spreadKeepsAllAndAvoidsBackToBackTopics() {
        val input = (0 until 300).map { Quotes.Quote("MSBW"[it % 4], "q$it", "a") } +
                (0 until 50).map { Quotes.Quote('H', "h$it", "a") }
        val out = Quotes.spread(input)
        assertEquals(input.toSet(), out.toSet())
        val repeats = out.zipWithNext().count { (a, b) -> a.category == b.category }
        assertEquals(0, repeats)
        assertEquals(out, Quotes.spread(input)) // deterministic
        assertTrue(out.size == 350)
    }
}
