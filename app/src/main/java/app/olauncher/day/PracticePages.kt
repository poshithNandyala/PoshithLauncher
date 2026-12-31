package app.olauncher.day

import androidx.appcompat.app.AlertDialog
import app.olauncher.helper.DeepFocus
import app.olauncher.helper.showToast
import java.time.DayOfWeek
import java.time.LocalDate

internal fun DayActivity.practice() = with(ui) {
    val stage = answers["stage"]?.toIntOrNull() ?: 0
    feature(scene.title, PracticePlan.cue(date),
        if (stage == 0) "Rehearse   ·   8 min" else "Continue rehearsal") { go(Page.REHEARSE) }
    link("Choose today’s scene", scene.title) { chooseScene() }
    if (PracticePlan.openingDays(date)) {
        note("Jan 1–4   ·   Practise a friendly approach at home or away. Choose another scene for regular work prompts.")
    }
    pair("Pause an urge", "Jot an idea", { go(Page.CHOICE) }, { go(Page.IDEA) })
    section("Try it in real life")
    link("Test a thought", answers["belief"] ?: "Turn a doubt into a small experiment") { go(Page.BELIEFS) }
    link("What happened?", "Expected, observed, learned") { go(Page.EVIDENCE) }
    link("Evening review", "Bring today’s notes together") { go(Page.EVENING) }
    if (date.dayOfWeek == DayOfWeek.SUNDAY) link("Review this week") { go(Page.WEEK) }
    section("Set up once   ·   Revisit when useful")
    link("My direction", "Four areas, ten years and my reasons") { go(Page.DIRECTION) }
    link("My role models", "A behaviour to try in a specific situation") { go(Page.MODELS) }
    link("One-day reset", "Morning exercises through evening synthesis") { go(Page.RESET) }
    section("My phone")
    check("Show a daily thought on Home", settings.showCue) {
        settings.showCue = it
    }
    note("Tap the thought under the clock to rehearse. Hold it to switch to the daily quote when both are on.")
    note("Hold Today on Home to pause an urge. Hold Practice to jot an idea. Hold Focus to pick a duration.")
}

private fun DayActivity.chooseScene() {
    val labels = PracticePlan.scenes.map { it.title } + "Follow the daily rotation"
    AlertDialog.Builder(this)
        .setTitle("One scene for today")
        .setItems(labels.toTypedArray()) { _, index ->
            flush()
            val selected = PracticePlan.scenes.getOrNull(index)?.id
            book.put(date, "scene", selected.orEmpty())
            book.put(date, "stage", "")
            // Keep anything the user has actually written, including their first action.
            refresh(top = true)
        }.show()
}

private val steps = listOf("Settle", "Choose one action", "Picture the result", "Face the obstacle",
    "Make an if–then plan", "Begin or set a time")
internal val stepMinutes = listOf(1, 1, 1, 2, 1, 2)

internal fun DayActivity.rehearse() = with(ui) {
    val i = answers["stage"]?.toIntOrNull()?.takeIf { it in steps.indices } ?: 0
    val previous = book.day(date.minusDays(1))
    val first = DayPlan.priorities(answers, previous).first().ifBlank { scene.action }
    val plan = answers["ifThen"] ?: scene.response
    heading(steps[i], "Step ${i + 1} of 6   ·   ${stepMinutes[i]} min")
    progress(i + 1, steps.size)
    when (i) {
        0 -> {
            link("Today’s scene", scene.title, "Change") { chooseScene() }
            highlight(PracticePlan.cue(date))
            note("Feel your feet on the floor. Notice a few breaths. You can begin while nervous, seated or walking. The timings are suggestions.")
            note("Picture one moment. Words, a sensation or a sound will do. You can add a photo if it helps.")
            photos.show(ui, scene)
        }
        1 -> {
            note("Choose one action within reach. This is also the first action in your morning plan.")
            answer("action0", "What will I actually do?", scene.action, previous["next0"].orEmpty())
            action("Use the example") { saveExample("action0", scene.action) }
        }
        2 -> {
            highlight(first)
            note("Imagine one useful result. Where are you? What do you hear, see or feel? Stay with the moment briefly.")
            answer("outcome", "Why would this matter to me?", scene.outcome)
            answer("expected", "What do I honestly expect will happen?", "They may be busy. I can still ask.")
        }
        3 -> {
            note(answers["outcome"] ?: scene.outcome)
            answer("obstacle", "What thought, feeling or habit could get in the way?", scene.obstacle)
            section("Rehearse both possibilities")
            highlight(scene.rehearse)
            note("Notice the thought. Try saying “I’m having the thought that…” and make room for the feeling while taking the next step.")
        }
        4 -> {
            note(answers["obstacle"] ?: scene.obstacle)
            answer("ifThen", "If that happens, what exactly will I do?", scene.response)
            action("Use the example") { saveExample("ifThen", scene.response) }
        }
        else -> {
            highlight(first)
            note(plan)
            link("Play my rehearsal", "Four scenes   ·   1 min") { playScene() }
            note("Take the first two minutes now, or give this action a time and a place.")
            answer("when", "When and where will I start?", "After breakfast at my desk")
            if (date == LocalDate.now()) action(if (DeepFocus.isActive(this@rehearse))
                "Return to Deep Focus" else "Start Deep Focus   ·   10 min", true) { startFocus(10) }
            link("Afterwards", "Compare my expectation with what happened") { go(Page.EVIDENCE) }
        }
    }
    fun move(next: Int) {
        flush()
        book.put(date, "stage", next.toString())
        refresh(top = true)
    }
    if (i == 0) action("Begin   →", true) { move(1) }
    else pair("Previous", if (i == steps.lastIndex) "Finish" else "Next   →",
        { move(i - 1) }, {
            if (i == steps.lastIndex) {
                flush()
                if (book.day(date)["action0"] == null) book.put(date, "action0", first)
                if (book.day(date)["ifThen"] == null) book.put(date, "ifThen", plan)
                book.put(date, "stage", "0")
                switch(Page.TODAY, date)
            } else move(i + 1)
        })
    if (i == steps.lastIndex) note("Finish puts the action and if–then plan in Today. Times written here are notes.")
}

private fun DayActivity.saveExample(key: String, value: String) {
    flush()
    if (book.day(date)[key].isNullOrBlank()) save(key, value)
    else AlertDialog.Builder(this).setTitle("Replace my words with the example?")
        .setNegativeButton("Keep mine", null)
        .setPositiveButton("Replace") { _, _ -> save(key, value) }.show()
}

private data class Belief(val thought: String, val reply: String, val test: String)
private val beliefs = listOf(
    Belief("I need to know everything first.", "I need enough information for one affordable test.",
        "Ask one customer about a recent problem before researching more."),
    Belief("People will think I’m awkward.", "I can handle a brief awkward moment.",
        "Introduce myself to someone who seems available. Observe their response."),
    Belief("The wrong idea will waste my chance.", "A small test can help me choose.",
        "Set one offer, a spending limit and a date to review it."),
    Belief("I must feel confident before selling.", "I can describe an honest offer while nervous.",
        "Explain one outcome, quote a price and ask if they would try it."),
    Belief("Taking a job means giving up.", "Work may give me skills, income and room to experiment.",
        "Compare one role’s pay, hours, learning and time left for the project."),
    Belief("One setback erased my progress.", "I can learn what triggered it and begin again.",
        "Change rooms, note the trigger and resume the next planned step."),
    Belief("Showing affection might seem strange.", "Small acts of care can feel natural.",
        "Ask a parent about their day and listen without checking my phone.")
)

internal fun DayActivity.beliefs() = with(ui) {
    heading("Test a thought", "One small experiment")
    note("Start with a thought you recognise today. Choose an example or write your own. Try three to five over the week.")
    val thought = answers["belief"]
    if (thought == null) {
        beliefs.forEach { b -> link(b.thought, b.reply) {
            book.put(date, "belief", b.thought)
            book.put(date, "reply", b.reply)
            book.put(date, "trial", b.test)
            refresh(top = true)
        } }
        section("My own thought")
    }
    answer("belief", "What is my mind telling me?", "I’m having the thought that…")
    answer("reply", "What feels honest and useful?", "I can respond well even if the result is uncertain.")
    answer("trial", "How could I test it today?", "One small, observable action")
    answer("expected", "What do I expect will happen?")
    action("Make this my first action", true) {
        flush()
        val trial = book.day(date)["trial"]
        if (trial != null) {
            book.put(date, "action0", trial)
            switch(Page.TODAY, date)
        } else showToast("Write a small experiment first.")
    }
    link("Record what happened", "The same three lines appear in your evening review") { go(Page.EVIDENCE) }
}

internal fun DayActivity.evidenceFields() = with(ui) {
    answers["belief"]?.let { note(it) }
    answers["trial"]?.let { note(it) }
    answer("expected", "I expected…", "A brief or awkward reply")
    answer("actual", "What actually happened?", "What did I see or hear?")
    answer("journal3", "What did reality teach me today?", "What will I keep or change?")
}

internal fun DayActivity.evidence() = with(ui) {
    heading("What happened?", "Three lines   ·   Saved as you type")
    note("A respectful approach is within my control. A sale or a friendship takes two people.")
    evidenceFields()
    action("Done", true) { back() }
}

internal fun DayActivity.ideas() = with(ui) {
    heading("Ideas", "Capture it   ·   Get back to work")
    answer("ideas", "What do I want to remember?", "One idea per line")
    action("Done", true) { back() }
    section("Previous 30 days")
    val recent = book.range(date.minusDays(30), date.minusDays(1)).filterValues { it.containsKey("ideas") }
    if (recent.isEmpty()) note("Older notes are also available in History.")
    recent.forEach { (day, row) ->
        link(day.label(), row.getValue("ideas").take(100)) { switch(Page.TODAY, day); go(Page.IDEA) }
    }
}
