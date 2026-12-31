package app.olauncher.day

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.time.LocalDate

// Journal and progress live in Android's private no-backup directory. ISO local
// dates sort chronologically. Using a row per field keeps edits independent.
class DayBook private constructor(context: Context) : SQLiteOpenHelper(
    context, File(context.noBackupFilesDir, "daybook.db").path, null, 1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE entries (day TEXT, field TEXT, value TEXT NOT NULL, PRIMARY KEY(day, field))")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun range(start: LocalDate, end: LocalDate): Map<LocalDate, Map<String, String>> {
        val days = linkedMapOf<LocalDate, MutableMap<String, String>>()
        readableDatabase.rawQuery(
            "SELECT day, field, value FROM entries WHERE day BETWEEN ? AND ? ORDER BY day DESC",
            arrayOf(start.toString(), end.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val day = LocalDate.parse(cursor.getString(0))
                days.getOrPut(day) { mutableMapOf() }[cursor.getString(1)] = cursor.getString(2)
            }
        }
        return days
    }

    fun day(date: LocalDate) = range(date, date)[date].orEmpty()

    fun put(date: LocalDate, key: String, value: String) {
        // Empty revisions stop a cleared long-term field from resurfacing.
        if (value.isBlank() && !key.startsWith("keep.") && !key.startsWith("offer.")) {
            writableDatabase.delete("entries", "day=? AND field=?", arrayOf(date.toString(), key))
        } else {
            writableDatabase.replaceOrThrow("entries", null, ContentValues().apply {
                put("day", date.toString())
                put("field", key)
                put("value", value)
            })
        }
    }

    fun delete(date: LocalDate) {
        writableDatabase.delete("entries", "day=?", arrayOf(date.toString()))
    }

    // Long-term exercises deliberately carry forward, while reviews and
    // practice notes are daily. Editing history never changes a later revision.
    fun latest(through: LocalDate, prefix: String, since: LocalDate = LocalDate.of(1, 1, 1)): Map<String, String> {
        return readableDatabase.rawQuery(
            """SELECT field, value, MAX(day) FROM entries
               WHERE day BETWEEN ? AND ? AND field GLOB ? GROUP BY field""",
            arrayOf(since.toString(), through.toString(), "$prefix*")
        ).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getString(0), cursor.getString(1)) }
        }
    }

    fun lastReset(through: LocalDate): Map<String, String> {
        // Keep the most recent answer for each horizon if a later reset only
        // updated one goal or the morning and evening were on separate days.
        return readableDatabase.rawQuery(
            """SELECT field, value, MAX(day) FROM entries
               WHERE day<=? AND field IN ('identity','vision','year','month','avoid','limits')
               GROUP BY field""",
            arrayOf(through.toString())
        ).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getString(0), cursor.getString(1)) }
        }
    }

    companion object {
        @Volatile private var instance: DayBook? = null
        fun get(context: Context): DayBook = instance ?: synchronized(this) {
            instance ?: DayBook(context.applicationContext).also { instance = it }
        }
    }
}
