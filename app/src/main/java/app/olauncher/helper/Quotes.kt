package app.olauncher.helper

import android.content.Context
import app.olauncher.R
import app.olauncher.data.Prefs
import java.util.TimeZone
import kotlin.random.Random

object Quotes {

    data class Quote(val category: Char, val text: String, val author: String)

    @Volatile
    private var ordered: List<Quote>? = null

    // ponytail: ~1000 short lines, parsed once per process on first use (a few ms)
    private fun load(context: Context): List<Quote> = ordered ?: synchronized(this) {
        ordered ?: context.resources.openRawResource(R.raw.quotes).bufferedReader().useLines { lines ->
            lines.mapNotNull { line ->
                val p = line.split('|')
                if (p.size == 3 && p[0].isNotEmpty() && p[1].isNotBlank()) Quote(p[0][0], p[1].trim(), p[2].trim()) else null
            }.toList()
        }.let { spread(it) }.also { ordered = it }
    }

    // Fixed shuffle (same order on every device/day), then never the same topic two days in a row
    // unless only one topic is left. O(n²), fine for a few thousand quotes.
    internal fun spread(quotes: List<Quote>): List<Quote> {
        val pool = quotes.shuffled(Random(2026)).toMutableList()
        val out = ArrayList<Quote>(pool.size)
        while (pool.isNotEmpty()) {
            val last = out.lastOrNull()?.category
            val i = pool.indexOfFirst { it.category != last }.takeIf { it >= 0 } ?: 0
            out += pool.removeAt(i)
        }
        return out
    }

    val INTERVAL_HOURS = intArrayOf(12, 24, 48, 72, 168)

    // Changes automatically every N hours (12h steps, aligned to local midnight/noon); no manual skipping
    fun current(context: Context): Quote? {
        val list = load(context)
        if (list.isEmpty()) return null
        val slot = slot(System.currentTimeMillis(), TimeZone.getDefault(), Prefs(context).quoteIntervalHours)
        return list[Math.floorMod(slot, list.size.toLong()).toInt()]
    }

    internal fun slot(now: Long, zone: TimeZone, hours: Int): Long =
        Math.floorDiv(now + zone.getOffset(now), hours * 3_600_000L)
}
