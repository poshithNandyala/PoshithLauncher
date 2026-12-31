package app.olauncher.day

import android.app.DatePickerDialog
import androidx.appcompat.app.AlertDialog
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun DayActivity.mission() = with(ui) {
    val month = YearMonth.from(date)
    val rows = book.range(month.atDay(1), month.atEndOfMonth())
    val direction = book.lastReset(date)
    heading(month.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + month.year, "Mission")
    val project = book.latest(date, "offer.", month.atDay(1))
    feature("Less preparation. More participation.", project["offer.pitch"]?.takeIf { it.isNotBlank() }
        ?: direction["month"] ?: PracticePlan.project, "Define my offer") { go(Page.OFFER) }
    if (PracticePlan.january(date)) {
        note("Jan 1–4   ·   Practise connection. Jan 5–31   ·   Test one offer. Keep time for paid work, applications and college.")
    }
    pair("Weekly review", "Money", { go(Page.WEEK) }, { go(Page.MONEY) })
    link("My direction", book.latest(date, "keep.mission")["keep.mission"]?.takeIf { it.isNotBlank() }
        ?: PracticePlan.direction) { go(Page.DIRECTION) }
    note("Aim for 10–15 customer conversations. Stretch to 20 if useful. Three offers are in my hands. A paid pilot depends on the customer too.")
    section("Log for ${date.label()}")
    DayPlan.metrics.forEach { metric ->
        val current = answers[metric.key]?.toIntOrNull() ?: 0
        val total = DayPlan.monthlyTotal(rows, month, metric)
        if (metric.key == "reviews") {
            link("Weekly reviews", "Review your evidence once a week", "$total / ${metric.target}") { go(Page.WEEK) }
        } else {
            counter(metric.label, current, total, metric.target) { delta ->
                val n = current + delta
                save(metric.key, if (n > 0) n.toString() else "")
            }
        }
    }
    section("Seven-day business experiment")
    val start = settings.experimentStart
    val today = LocalDate.now()
    val day = DayPlan.experimentDay(start, date)
    if (date == today && day == null) {
        action(if (start == null) "Start day 1 today" else "Begin another week", true) {
            settings.experimentStart = today
            refresh()
        }
    }
    if (day == null && PracticePlan.openingDays(date)) note("Start when you’re ready. January 5 is a suggestion.")
    DayPlan.firstWeek.forEachIndexed { index, text ->
        if (index == day) highlight("Day ${index + 1}    $text")
        else note("${index + 1}    $text")
    }
    answer("problem", "Which problem am I testing today?", "Who has it and how do they solve it now?")
    answer("lesson", "What did a customer actually do or say?", "Include an offer, objection or commitment.")
    section("A year from now")
    note(direction["year"] ?: "Launch and test a business with paying customers. Build reliable income through work, freelancing or sales.")
    note("Practise pitching, handle rejection, share what I build, protect sleep and movement, choose my responses and stay close to people.")
    section("Two tracks")
    note("Give the business two to three focused hours. Give income or college work a focused hour. Document the work for content.")
    note("First independent income → ₹10,000 from customers → repeatable revenue → profit → team and systems → sustainable growth.")
    section("My direction")
    for ((key, label) in listOf("avoid" to "Anti-vision", "vision" to "Vision", "identity" to "Identity", "limits" to "What I protect")) {
        direction[key]?.let { note("$label    $it") }
    }
    link("Review my direction", "Open the one-day reset") { go(Page.RESET) }
}

internal fun DayActivity.weekly() = with(ui) {
    val start = DayPlan.weekStart(date)
    val end = DayPlan.weekEnd(date)
    val week = book.range(start, end)
    heading("Weekly review", "${start.dayOfMonth} ${start.month.name.take(3)}  –  ${end.label()}")
    val reviewed = week.entries.find { it.value["reviews"] == "1" }?.key
    if (reviewed != null && reviewed != date) {
        note("Review already logged on ${reviewed.label()}.")
        action("Open that review") { switch(Page.TODAY, reviewed); go(Page.WEEK) }
    }
    val totals = DayPlan.metrics.filter { it.key != "reviews" }.map { m ->
        val total = week.values.sumOf { it[m.key]?.toIntOrNull() ?: 0 }
        "$total   ${m.label}"
    }
    highlight(totals.joinToString("\n"))
    section("What I tried")
    week.forEach { (day, row) ->
        val evidence = listOfNotNull(row["trial"], row["expected"]?.let { "Expected   $it" },
            row["actual"]?.let { "Observed   $it" }, row["journal3"], row["lesson"])
        if (evidence.isNotEmpty()) {
            note(day.label())
            highlight(evidence.joinToString("\n"))
        }
    }
    if (date.plusDays(7).month != date.month) link("Review this month’s money") { go(Page.MONEY) }
    answer("weeklyEvidence", "What did people pay for, try or decline? What did I learn?")
    answer("weeklyDecision", "What will I continue, change or drop next week?")
    answer("weeklyPattern", "Which trigger kept returning? Did I spend less time stuck or return sooner?")
    answer("weeklyCare", "How did I look after sleep, food, movement and relationships?")
    answer("weeklyPlan", "If I hit the same obstacle next week, what will I do first?")
    if (reviewed == null || reviewed == date) {
        check("Count this week’s review", reviewed == date) {
            save("reviews", if (it) "1" else "")
        }
    }
    action("Done", true) { back() }
}

internal fun DayActivity.history() = with(ui) {
    heading("History", "Stored only on this device")
    val month = YearMonth.from(date)
    val rows = book.range(month.atDay(1), month.atEndOfMonth())
    note("A new local day starts at midnight. Entries stay here until deleted or the app’s data is cleared.")
    action("Choose a date") {
        DatePickerDialog(this@history, { _, y, m, d ->
            switch(Page.HISTORY, LocalDate.of(y, m + 1, d))
        }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
            datePicker.maxDate = System.currentTimeMillis()
            show()
        }
    }
    link("Open ${date.label()}", "View or update this day") { switch(Page.TODAY, date) }
    section(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)))
    if (rows.isEmpty()) note("No entries this month.")
    rows.forEach { (day, row) ->
        val detail = row["journal0"] ?: row["action0"] ?: row["lesson"] ?: row["ideas"] ?: row["actual"] ?: row["vision"]
            ?: if (row["reviews"] == "1") "Weekly review" else "View saved entries"
        link(day.label(), detail.take(90), "${DayPlan.scoreFor(row)} / 6") { switch(Page.TODAY, day) }
    }
    if (rows.containsKey(date)) {
        action("Delete entries for ${date.label()}") {
            AlertDialog.Builder(this@history)
                .setTitle("Delete ${date.label()}?")
                .setMessage("This permanently removes this day’s entries and plan changes. An older saved plan can become current again. Scene photos are managed separately in Practice.")
                .setNegativeButton("Keep", null)
                .setPositiveButton("Delete") { _, _ ->
                    book.delete(date)
                    refresh()
                }.show()
        }
    }
}
