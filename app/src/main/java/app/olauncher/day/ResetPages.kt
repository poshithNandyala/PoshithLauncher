package app.olauncher.day

import java.time.LocalDate

internal fun DayActivity.reset() = with(ui) {
    val active = answers["reset"] == "1"
    heading("One-day reset", "Direction   ·   Once a year or as needed")
    note("Set aside one day to rethink your direction. If you’ve already done the morning exercises on paper, go straight to the evening synthesis.")
    if (date == LocalDate.now()) {
        if (!active) {
            note("Use your enabled alert times with deeper questions for one day. Your regular plan returns the next morning.")
        }
        action(if (active) "Use regular prompts today" else "Use reset prompts today", !active) {
            save("reset", if (active) "" else "1")
        }
        val tomorrow = date.plusDays(1)
        val planned = book.day(tomorrow)["reset"] == "1"
        action(if (planned) "Cancel tomorrow’s reset" else "Plan a reset for tomorrow") {
            book.put(tomorrow, "reset", if (planned) "" else "1")
            refresh()
        }
        if (!settings.enabled || !DayReminders.available(this@reset)) {
            link("Enable reminders", "You can still complete every exercise here.") { go(Page.REMINDERS) }
        }
    }
    section("The three phases")
    link("1    Morning reset", "Current patterns, anti-vision, vision and identity") { go(Page.EXCAVATION) }
    link("2    Daytime reflections", "Notice what you do when nobody is watching") { go(Page.ROUTINE) }
    link("3    Evening synthesis", "Name the obstacle and plan your next steps") { go(Page.SYNTHESIS) }
    section("During a walk or break")
    answer("image", "What could I do if I let go of how people see me?")
    answer("risk", "Where am I choosing safety at the cost of feeling alive?")
    answer("step", "What small act tomorrow would match the person I want to be?")
    section("The person I’m becoming")
    note(identityStatements.joinToString("\n\n"))
    note("Adapted from Dan Koe’s one-day exercise. Use the suggestions as starting points. Write your own answers.")
}

private val identityStatements = listOf(
    "I can act while I feel uncertain.",
    "I learn by experimenting, listening and trying again.",
    "I notice thoughts and feelings before I choose my response.",
    "I’m willing to be new, hear no and make mistakes.",
    "I create more value than I consume.",
    "I make room for food, exercise, recovery and sleep.",
    "I express care in small, consistent actions.",
    "When I fall short, I learn and come back."
)

internal fun DayActivity.excavation() = with(ui) {
    heading("Morning reset", "Phase 1   ·   15–30 minutes")
    note("Saved on this device as you type. Return later if you need time to think.")
    section("A    What I tolerate")
    answer("tolerate", "What everyday dissatisfaction have I got used to?", "Think of work, money, health, attention or relationships.")
    answer("complaints", "Which three complaints keep coming up without anything changing?")
    answer("evidence", "For each one, what do my actions suggest I’m actually choosing?")
    answer("truth", "What would I find hard to admit to someone I respect?")
    section("B    Anti-vision")
    note("Imagine the consequences of repeating a pattern. This is a possibility you can change.")
    answer("five", "In ${date.year + 5}, how would a normal Tuesday feel if nothing changed?",
        "Waking, meals, work, people and the last hour of the day…")
    answer("ten", "By ${date.year + 10}, which opportunities or connections might I have lost?")
    answer("end", "At the end of my life, what would I regret never trying or expressing?")
    answer("mirror", "Who reminds me of that possible future? What do I feel when I think of them?")
    section("C    Hidden patterns")
    answer("oldIdentity", "Which old label would I need to let go of? What social cost do I fear?")
    answer("reason", "What reason for delaying am I reluctant to admit?")
    answer("protection", "What might I be shielding myself from? What does that cost me?")
    answer("loop", "Which trigger, automatic action, possible reward and new response can I test?",
        "Uncertainty → more research → feeling prepared → ask a customer.")
    section("D    Vision")
    answer("visionDay", "What would I love an ordinary Tuesday in ${date.year + 3} to look like?",
        "Building a useful company, income, a strong body, a clear mind, time with people and new experiences…")
    section("E    Identity")
    answer("identity", "What would I need to believe about myself to live that way?",
        "I’m someone who acts even when I feel uncertain.")
    answer("thisWeek", "What will I do this week to practise that identity?")
    action("Finish the morning", true) { back() }
}

internal fun DayActivity.synthesis() = with(ui) {
    heading("Evening synthesis", "Phase 3   ·   After observing the day")
    note("Look at what actually happened today. Test your explanation against the evidence.")
    observations()
    section("The obstacle")
    answer("stuck", "After today, what best explains why I’ve been stuck?",
        "Was I waiting to feel ready before I acted?")
    answer("pattern", "Which recurring thought or pattern got in the way? What was I trying to protect?",
        "Name the pattern and the relief I hoped it would bring.")
    section("Direction")
    answer("avoid", "In one sentence, what do I refuse to let my life become?",
        "I don’t want years of research to pass without testing a real offer.")
    answer("vision", "In one sentence, what kind of life am I building?",
        "Build useful things, act with courage and share ordinary days with people I love.")
    answer("limits", "What am I unwilling to sacrifice while doing it?",
        "Sleep, health, integrity, relationships and life right now.")
    section("My mission")
    answer("year", "What one result in a year would prove the pattern changed?",
        "Launch a business with paying customers and build reliable income.")
    answer("month", "What must I test, learn or deliver in the next month to keep that possible?",
        "Have 10–15 customer conversations, make three offers and test one paid pilot.")
    note("Choose two or three actions and give each a time. Your first action appears on Today.")
    tomorrow()
    action("Save my direction", true) {
        flush()
        back()
    }
    link("Five-minute journal") { go(Page.EVENING) }
}
