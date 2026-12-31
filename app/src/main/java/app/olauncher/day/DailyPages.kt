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
    val priorities = DayPlan.priorities(answers, book.day(date.minusDays(1)))
    val main = priorities.firstOrNull { it.isNotBlank() } ?: suggestion()
    val evening = current && LocalTime.now() >= slots.first { it.moment == Moment.EVENING }.time
    val score = DayPlan.scoreFor(answers)
    val inline = if (current) DayReminders.onTimer()?.moment else null
    when {
        reset -> feature("One-day reset", if (evening) "What kept me stuck today?" else "What am I ready to change?",
            if (evening) "Write my synthesis" else "Open the reset") {
            if (evening) showMoment(Moment.EVENING) else go(Page.RESET)
        }
        inline != null && inline.isReflection && !answers.containsKey(inline.name) ->
            feature("Check in   ·   1 min", PracticePlan.prompt(inline, social, false),
                "Pause and answer") { showMoment(inline) }
        evening -> feature("Evening   ·   5 min", PracticePlan.prompt(Moment.EVENING, social, false),
            "Review today") { showMoment(Moment.EVENING) }
        else -> feature(if (!current) "Day review" else if (social) "Today   ·   Connection" else "Today   ·   First action",
            main, "Edit my plan") { showMoment(Moment.MORNING) }
    }
    if (current) {
        val minutes = Prefs(this@today).focusMinutes
        val running = DeepFocus.isActive(this@today)
        pair(if (running) "Resume focus" else "Focus  ·  $minutes min", "Pause an urge",
            { startFocus(minutes) }, { go(Page.CHOICE) })
    }
    if (current && (!settings.enabled || !DayReminders.available(this@today))) {
        link(if (settings.enabled) "Allow notifications" else "Set up reminders",
            "Morning, six check-ins and evening") { go(Page.REMINDERS) }
    }
    val basics = PracticePlan.commitments
    val count = basics.count { answers["score$it"] == "1" }
    section("Three commitments    $count / 3")
    progress(count, 3)
    val actions = listOf("One work step, however small", "A walk, a meal or rest", "A conversation or act of care")
    basics.forEachIndexed { index, key ->
        check(actions[index], answers["score$key"] == "1") { save("score$key", if (it) "1" else "") }
    }
    answers["when"]?.let { note(it) }
    priorities.filter { it.isNotBlank() }.drop(1).forEach { note(it) }
    if (current && settings.enabled && DayReminders.available(this@today)) {
        settings.next(ZonedDateTime.now())?.let {
            val nextDate = it.at.toLocalDate()
            val whenLabel = if (nextDate == date) "Next" else "Tomorrow"
            val next = if (nextDate == date) answers else book.day(nextDate)
            val connection = next["reset"] != "1" && PracticePlan.social(nextDate, next["scene"])
            link("$whenLabel   ·   ${it.slot.time.label()}", PracticePlan.title(it.slot.moment, connection)) {
                if (nextDate == date) showMoment(it.slot.moment) else go(Page.REMINDERS)
            }
        }
    }
    section("Plan and reflect")
    link("Morning plan", "Choose an action and rehearse the hard part") { go(Page.MORNING) }
    val answered = slots.count { it.moment.isReflection && answers.containsKey(it.moment.name) }
    link("Daily routine", "Questions and times", "$answered / 6") { go(Page.ROUTINE) }
    link("Evening journal", "Compare expectations with reality and plan tomorrow") { go(Page.EVENING) }
    pair("Practise", "Jot an idea", { go(Page.PRACTICE) }, { go(Page.IDEA) })
    if (!current || reset) link("One-day reset", "Morning, six pauses and evening synthesis") { go(Page.RESET) }
    if (!current) link("Choice points", "Triggers and responses") { go(Page.CHOICE) }
    if (date.dayOfWeek == DayOfWeek.SUNDAY || answers["reviews"] == "1") {
        link("Weekly review", "What changed after I acted?") { go(Page.WEEK) }
    }
    section("Daily actions   ·   $score of 6")
    note("The three commitments above count here too.")
    progress(score, 6)
    DayPlan.score.forEachIndexed { i, value ->
        if (i in basics) return@forEachIndexed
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
    val suggestion = suggestion()
    link("Rehearse one action", "${scene.title}   ·   8 minutes") { go(Page.REHEARSE) }
    if (social) note("Look for mutual interest. One friendly hello is enough. Enjoy a moment without recording it.")
    else note("Less preparation. More participation. Pick a time and a person for each action.")
    if (previous["next0"] != null) note("Last night’s plan is here. Adjust it for today.")
    listOf(if (social) "Where could I start a conversation?" else "What will I make, test or deliver?", "What will I do for income or college?",
        "How will I care for my body or someone I love?").forEachIndexed { i, question ->
        val hint = listOf(suggestion, "1:30 PM  ·  Send a proposal or apply for a role.",
            "5 PM  ·  Walk, then share a phone-free meal.")[i]
        answer("action$i", question, hint, previous["next$i"].orEmpty())
    }
    answer("ifThen", "If I start avoiding the hard part, what will I do?",
        scene.response)
    action("Use this plan", true) { back() }
    if (date == LocalDate.now()) {
        link("Start with ten minutes", "Deep Focus") { startFocus(10) }
    }
}

internal fun DayActivity.routine() = with(ui) {
    val reset = answers["reset"] == "1"
    heading("Daily routine", if (reset) "Reset day" else "Local time")
    note("Tap a question to check in. Adjust times under Alerts.")
    val slots = settings.slots()
    val now = LocalTime.now()
    val current = slots.lastOrNull { it.time <= now }?.moment
    for (slot in slots) {
        val m = slot.moment
        val title = if (reset && m == Moment.EVENING) "Evening synthesis" else PracticePlan.title(m, social)
        val detail = if (answers[m.name] != null) "Answered  ·  ${answers[m.name]}" else PracticePlan.prompt(m, social, reset)
        val prefix = if (date == LocalDate.now() && m == current) "Now   ·   " else ""
        if (m.resetPrompt == null) {
            section("$prefix${slot.time.label()}    $title")
            note(detail)
            if (!social && m == Moment.BUILD && date == LocalDate.now()) {
                action("Start Deep Focus   ·   60 min") { startFocus(60) }
            }
        } else link("$prefix${slot.time.label()}    $title", detail) { showMoment(m) }
    }
    action("Done") { back() }
}

internal fun DayActivity.checkIn() = with(ui) {
    val reset = answers["reset"] == "1"
    val time = settings.slots().first { it.moment == moment }.time
    heading(PracticePlan.title(moment, social), "${time.label()}   ·   30–60 seconds")
    val question = PracticePlan.prompt(moment, social, reset)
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
    val compare = social || listOf("belief", "expected", "stage", "actual").any { answers.containsKey(it) }
    if (compare) {
        section("Compare with reality")
        evidenceFields()
    } else link("Test an expectation", "What did I expect and what happened?") { go(Page.EVIDENCE) }
    DayPlan.journal.forEachIndexed { i, question ->
        if (i == 4) tomorrow()
        else if (i != 3 || !compare) answer("journal$i", question)
    }
    if (answers["reset"] == "1") link("Evening synthesis", "Bring the reset together") { go(Page.SYNTHESIS) }
    if (date.dayOfWeek == DayOfWeek.SUNDAY) link("Review this week") { go(Page.WEEK) }
    if (date.dayOfMonth == date.lengthOfMonth()) link("Monthly money review") { go(Page.MONEY) }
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
    answer("next0", DayPlan.journal.last(), PracticePlan.suggested(date.plusDays(1), null,
        DayPlan.experimentDay(settings.experimentStart, date.plusDays(1))))
    answer("next1", "What else will I make time for?", "5 PM  ·  Walk and have dinner with family.")
    answer("next2", "One more action, if useful", "10:30 PM  ·  Put the phone outside the bedroom.")
    note("These appear in tomorrow’s plan. Times written here are notes. Change the schedule in Alerts.")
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
