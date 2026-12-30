package app.olauncher.day

import app.olauncher.data.Prefs
import app.olauncher.helper.DeepFocus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

internal fun DayActivity.today() = with(ui) {
    val current = date == LocalDate.now()
    val reset = answers["reset"] == "1"
    val slots = settings.slots()
    val day = DayPlan.experimentDay(settings.experimentStart, date)
    val priorities = DayPlan.priorities(answers, book.day(date.minusDays(1)))
    val main = priorities.firstOrNull { it.isNotBlank() }
        ?: day?.let { DayPlan.firstWeek[it] }
        ?: "Pick one problem. Reach out to three potential customers."
    val evening = current && LocalTime.now() >= slots.first { it.moment == Moment.EVENING }.time
    val score = DayPlan.scoreFor(answers)
    heading(if (current) "Today" else "Day review", "Daily actions    $score / 6")
    progress(score, 6)
    if (current && (!settings.enabled || !DayReminders.available(this@today))) {
        link(if (settings.enabled) "Allow notifications" else "Set up reminders",
            "Morning, reflections and evening review") { go(Page.REMINDERS) }
    }
    if (reset || !current) link(if (reset) "Reset day" else "Reset exercises",
        "Morning, six pauses and evening synthesis") { go(Page.RESET) }
    if (evening) {
        link(if (reset) "Write my evening synthesis" else "Review today",
            "Set tomorrow’s first action") { showMoment(Moment.EVENING) }
    }
    section(if (day == null) "First action" else "Experiment   ·   Day ${day + 1} of 7")
    highlight(main) { go(Page.MORNING) }
    priorities.filter { it.isNotBlank() }.drop(1).forEach { note(it) }
    if (current) {
        val minutes = Prefs(this@today).focusMinutes
        val running = DeepFocus.isActive(this@today)
        action(if (running) "Return to Deep Focus" else "Start Deep Focus   ·   $minutes min", true) {
            if (running) DeepFocus.open(this@today) else startFocus(minutes)
        }
        link("Pause an urge", "Choose a response or start a 10-minute focus session") { go(Page.CHOICE) }
        if (settings.enabled && DayReminders.available(this@today)) {
            val now = ZonedDateTime.now()
            settings.next(now)?.let {
                val whenLabel = if (it.at.toLocalDate() == date) "Next" else "Tomorrow"
                link("$whenLabel   ·   ${it.slot.time.label()}", it.slot.moment.title) { go(Page.ROUTINE) }
            }
        }
    }
    if (!current && answers.keys.any { it.startsWith("trigger") }) {
        link("Choice points", "Review the triggers and responses I recorded") { go(Page.CHOICE) }
    }
    section("Plan and reflect")
    link("Morning plan", "Choose up to three actions") { go(Page.MORNING) }
    val answered = slots.count { it.moment.isReflection && answers.containsKey(it.moment.name) }
    link("Daily routine", "Six reflection questions and today’s schedule", "$answered / 6") { go(Page.ROUTINE) }
    link("Evening journal", "Five questions and tomorrow’s plan") { go(Page.EVENING) }
    if (date.dayOfWeek == DayOfWeek.SUNDAY || answers["reviews"] == "1") {
        link("Weekly review", "What changed after I acted?") { go(Page.WEEK) }
    }
    section("Daily actions   ·   $score of 6")
    DayPlan.score.forEachIndexed { i, value ->
        check(value, answers["score$i"] == "1") { save("score$i", if (it) "1" else "") }
    }
    note("A missed action is a clue. Pick the next useful step.")
    link("Log my progress", "Conversations, tests, customers, exercise and content") { go(Page.MISSION) }
}

internal fun DayActivity.morning() = with(ui) {
    heading("Morning plan", "2 minutes   ·   Saved as you type")
    val reset = book.lastReset(date)
    reset["identity"]?.let { highlight(it) }
    val previous = book.day(date.minusDays(1))
    val day = DayPlan.experimentDay(settings.experimentStart, date)
    val suggestion = day?.let { DayPlan.firstWeek[it] } ?: "8:30 AM  ·  Send a simple offer to one customer."
    note("Less preparation. More participation. Pick a time and a person for each action.")
    if (previous["next0"] != null) note("Last night’s plan is here. Adjust it for today.")
    listOf("What will I make, test or deliver?", "What will I do for income or college?",
        "How will I care for my body or someone I love?").forEachIndexed { i, question ->
        val hint = listOf(suggestion, "1:30 PM  ·  Send a proposal or apply for a role.",
            "5 PM  ·  Walk, then share a phone-free meal.")[i]
        answer("action$i", question, hint, previous["next$i"].orEmpty())
    }
    answer("ifThen", "If I start avoiding the hard part, what will I do?",
        "If I open another research tab, I’ll first message a customer.")
    action("Use this plan", true) { back() }
    if (date == LocalDate.now()) {
        link("Start a business block", "One focused hour to build or deliver") { startFocus(60) }
    }
}

internal fun DayActivity.routine() = with(ui) {
    val reset = answers["reset"] == "1"
    heading("Daily routine", if (reset) "Reset day" else "Local time")
    note("Tap a question to check in. Adjust times and alerts under Reminders.")
    val slots = settings.slots()
    val now = LocalTime.now()
    val current = slots.lastOrNull { it.time <= now }?.moment
    for (slot in slots) {
        val m = slot.moment
        val title = if (reset && m == Moment.EVENING) "Evening synthesis" else m.title
        val detail = if (answers[m.name] != null) "Answered  ·  ${answers[m.name]}" else m.question(reset)
        val prefix = if (date == LocalDate.now() && m == current) "Now   ·   " else ""
        if (m.resetPrompt == null) {
            section("$prefix${slot.time.label()}    $title")
            note(detail)
            if (m == Moment.BUILD && date == LocalDate.now()) {
                action("Start Deep Focus   ·   60 min") { startFocus(60) }
            }
        } else link("$prefix${slot.time.label()}    $title", detail) { showMoment(m) }
    }
    action("Done") { back() }
}

internal fun DayActivity.checkIn() = with(ui) {
    val reset = answers["reset"] == "1"
    val time = settings.slots().first { it.moment == moment }.time
    heading(moment.title, "${time.label()}   ·   30–60 seconds")
    val question = moment.question(reset)
    highlight(question)
    if (reset) note(moment.prompt)
    answer(moment.name, "What do I notice? What will I do next?", "One honest sentence")
    action("Done", true) { back() }
    if (date == LocalDate.now()) link("I’m stuck", "Try a choice point") { go(Page.CHOICE) }
}

internal fun DayActivity.evening() = with(ui) {
    heading("Evening journal", "5 minutes   ·   Saved as you type")
    val score = DayPlan.scoreFor(answers)
    note("$score of 6 daily actions. Write one line per question.")
    progress(score, 6)
    observations()
    DayPlan.journal.forEachIndexed { i, question ->
        if (i == 4) tomorrow()
        else answer("journal$i", question)
    }
    if (answers["reset"] == "1") link("Evening synthesis", "Bring the reset together") { go(Page.SYNTHESIS) }
    if (date.dayOfWeek == DayOfWeek.SUNDAY) link("Review this week") { go(Page.WEEK) }
    action("Finish review", true) { back() }
}

internal fun DayActivity.observations() = with(ui) {
    val notes = settings.slots().mapNotNull { slot ->
        answers[slot.moment.name]?.let { "${slot.time.label()}    $it" }
    }
    val choices = choiceNotes()
    if (notes.isNotEmpty() || choices.isNotEmpty()) {
        section("What I noticed today")
        notes.forEach { note(it) }
        choices.forEach { note(it) }
    }
}

internal fun DayActivity.tomorrow() = with(ui) {
    section("Tomorrow   ·   ${date.plusDays(1).label()}")
    answer("next0", DayPlan.journal.last(), "8:30 AM  ·  Present my offer to a real person.")
    answer("next1", "What else will I make time for?", "5 PM  ·  Walk and have dinner with family.")
    answer("next2", "One more action, if useful", "10:30 PM  ·  Put the phone outside the bedroom.")
    note("These appear in tomorrow’s plan. Times written here are notes. Change alerts in Reminders.")
}

private val alternatives = listOf(
    "Uncertainty" to "Ask one person about the last time this problem happened. Test a small offer.",
    "Loneliness" to "Move to a shared space or call someone. Ask about their day.",
    "Fear of judgment" to "Publish a rough first version or ask someone for feedback.",
    "Boredom" to "Let the feeling be there. Choose an offline activity and begin.",
    "Career worries" to "Send one application or proposal before looking at more listings.",
    "Difficult work" to "Open the unfinished task and work on the first step for ten minutes.",
    "Overthinking" to "Write the question down for later. Do one small thing I value now.",
    "A setback" to "Name the trigger, change rooms and resume with the next small action.",
    "Stress" to "Take a walk or tackle the smallest part of the stressful task.",
    "Late-night scrolling" to "Leave the phone away from the bed and start winding down.",
    "A strong urge" to "Notice the feeling without judging it. Change surroundings and give it ten minutes."
)

private fun DayActivity.choiceNotes(): List<String> {
    val last = answers["choiceIndex"]?.toIntOrNull() ?: 0
    return (0..last).mapNotNull { index ->
        val suffix = if (index == 0) "" else index.toString()
        val trigger = answers["trigger$suffix"] ?: return@mapNotNull null
        listOfNotNull(trigger, answers["hook$suffix"], answers["response$suffix"],
            answers["recovery$suffix"]).joinToString("  ·  ")
    }
}

internal fun DayActivity.choice() = with(ui) {
    heading("Choice point", "Pause   ·   Notice   ·   Choose")
    val index = answers["choiceIndex"]?.toIntOrNull() ?: 0
    val suffix = if (index == 0) "" else index.toString()
    val trigger = answers["trigger$suffix"]
    val alternative = alternatives.firstOrNull { it.first == trigger }
    if (alternative == null) {
        note("What happened just before I reached for a distraction?")
        alternatives.forEach { (name, _) ->
            link(name) {
                book.put(date, "trigger$suffix", name)
                refresh(top = true)
            }
        }
    } else {
        link("Trigger", alternative.first, "Change") { save("trigger$suffix", "") }
        highlight(alternative.second)
        note("I’m having the thought that… I can make room for this feeling and still choose my next action.")
        answers["ifThen"]?.let { note(it) }
        answer("hook$suffix", "What did I want to do automatically? What relief was I hoping for?")
        answer("response$suffix", "Which value matters now? What can I choose instead?", "Courage, care, independence…")
        if (date == LocalDate.now()) {
            action("Start Deep Focus   ·   10 min", true) { startFocus(10) }
        }
        answer("recovery$suffix", "What helped me return? How long did it take?", "An estimate is enough.")
        check("I practised choosing my response", answers["score2"] == "1") {
            save("score2", if (it) "1" else "")
        }
        action("Done") { back() }
        link("Log another choice", "Keep this entry and start a new one") {
            book.put(date, "choiceIndex", (index + 1).toString())
            refresh(top = true)
        }
    }
    if (index > 0) {
        section("Earlier choices")
        choiceNotes().take(index).forEach { note(it) }
    }
}
