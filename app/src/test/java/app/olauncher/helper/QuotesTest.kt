package app.olauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuotesTest {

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
