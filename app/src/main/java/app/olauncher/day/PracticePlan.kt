package app.olauncher.day

import java.time.LocalDate
import java.time.YearMonth

internal data class Scene(
    val id: String, val title: String, val action: String, val outcome: String,
    val obstacle: String, val response: String, val rehearse: String
)

/** Built-in copy only. Lock-screen and focus prompts never use free text from the journal. */
internal object PracticePlan {
    const val direction = "I want an independent life built on useful work, commercial and social skills, health and relationships. I want money for freedom, security and experiences. I can enjoy an ordinary day now."
    const val project = "Test one small paid offer using skills I already have. Practise starting conversations even when I feel uncertain."
    val commitments = listOf(0, 3, 4)

    private val cues = listOf(
        "I can take a useful action while feeling uncertain.",
        "I learn by making a clear attempt and seeing what happens.",
        "I can aim high and make time for people, health and joy today.",
    )

    fun cue(date: LocalDate) = cues[Math.floorMod(date.toEpochDay(), cues.size.toLong()).toInt()]

    val scenes = listOf(
        Scene("offer", "Make an offer", "Show my current demo to one potential customer.",
            "I understand what they need and whether a small paid pilot would help.",
            "I add another feature because hearing no feels hard.",
            "If I reach for another feature, I’ll show the demo to one person first.",
            "Picture opening the demo. Ask what they use now. Explain one result, a price and a delivery date. If they agree, confirm the scope. If they decline, thank them and ask how they handle it today."),
        Scene("income", "Pursue paid work", "Send one specific proposal or job application.",
            "I create an income option and keep room to experiment.",
            "I keep searching for the perfect listing.",
            "If I start browsing again, I’ll send one relevant work sample first.",
            "Picture a client reading two sentences about their problem. If they’re interested, agree on a next step. If they pass, record what you learned and choose the next lead."),
        Scene("body", "Care for my body", "Take a walk after lunch and protect bedtime.",
            "I get daylight, a break from the screen and time to wind down.",
            "I decide one more task cannot wait.",
            "If I reach for the laptop after lunch, I’ll put my shoes on first.",
            "Feel your feet on the ground. See the first turn of the walk. If time is short, take a smaller loop. Tonight, leave the phone away from the bed."),
        Scene("hello", "Start a conversation", "Say hello to someone who seems open to talking.",
            "I hear someone’s story and we might share a small experience.",
            "I imagine being judged and hide in my phone.",
            "If I reach for my phone because I’m nervous, I’ll put it away and say hello.",
            "Picture a shared space. Leave people who look busy in peace. Try “Hi, I’m Poshith. What brings you here?” Listen, ask a follow-up, maybe invite them for chai. If they seem uninterested, say “Nice meeting you” and give them space."),
        Scene("attention", "Protect attention", "Spend ten minutes solving the next concrete problem.",
            "I can finish one useful task and enjoy the evening.",
            "When the work gets confusing, I reach for short videos.",
            "If I reach for a feed, I’ll put my phone away, name the problem and try for five minutes.",
            "Notice your hand moving to the phone. Imagine setting it down. If you’re still stuck after five minutes, write one precise question and ask for help."),
        Scene("care", "Express care", "Ask a parent or friend about their day and listen.",
            "Someone I care about feels heard.",
            "I worry that a kind gesture will seem strange.",
            "If I hesitate, I’ll offer help or share a phone-free meal.",
            "Hear their voice. Ask one genuine question, then wait. If they’re busy, agree on another time. Show appreciation for one specific thing."),
        Scene("review", "Review and contribute", "Share one useful lesson from something I actually tried.",
            "Someone benefits from the attempt and I learn from feedback.",
            "I feel I have to look experienced before sharing.",
            "If I keep polishing, I’ll send a short, honest version to one person.",
            "Imagine showing a rough result and listening to a question. If it falls flat, ask what would make it more useful. Pick one change for next week.")
    )
    private val connection = listOf(
        "Say hello to someone who seems open to talking. Let the reply set the pace.",
        "Ask a follow-up question. Listen without checking my phone.",
        "Offer chai or a walk if there’s mutual interest. Leave room for a no.",
        "Send a thoughtful follow-up. Enjoy part of the day without documenting it."
    )

    fun january(date: LocalDate) = YearMonth.from(date) == YearMonth.of(2027, 1)
    fun openingDays(date: LocalDate) = january(date) && date.dayOfMonth <= 4

    fun scene(date: LocalDate, selection: String?): Scene {
        scenes.find { it.id == selection }?.let { return it }
        return when {
            openingDays(date) -> scenes.first { it.id == "hello" }
            january(date) && date.dayOfMonth == 5 -> scenes.first()
            else -> scenes[date.dayOfWeek.value - 1]
        }
    }

    fun social(date: LocalDate, selection: String?) =
        scene(date, selection).id == "hello" && (openingDays(date) || selection == "hello")

    fun suggested(date: LocalDate, selection: String?, experimentDay: Int?): String {
        if (openingDays(date) && social(date, selection)) return connection[date.dayOfMonth - 1]
        if (selection != null && scenes.any { it.id == selection }) return scene(date, selection).action
        if (experimentDay != null) return DayPlan.firstWeek[experimentDay]
        if (january(date)) return when (date.dayOfMonth) {
            in 5..10 -> "Pick one group and one problem. Ask three people how they handle it now."
            in 11..17 -> "Test one small software offer. Ask about scope, price and a paid pilot."
            in 18..24 -> "Deliver the smallest useful version or ask what kept someone from saying yes."
            else -> "Review actual replies, payments and costs. Decide what to change next."
        }
        return "Pick one problem. Reach out to three potential customers."
    }

    fun title(moment: Moment, social: Boolean): String = if (social) when (moment) {
        Moment.BUILD -> "Time to explore"
        Moment.CREATE -> "First hello"
        Moment.COURAGE -> "Courage"
        Moment.LEARN -> "Listen"
        Moment.CUSTOMER -> "Shared experience"
        else -> moment.title
    } else moment.title

    fun prompt(moment: Moment, social: Boolean, reset: Boolean): String {
        if (reset) return moment.question(true)
        if (social) return when (moment) {
            Moment.MORNING -> "Where could I say hello today? Rehearse a warm reply and a polite goodbye."
            Moment.BUILD -> "Put the phone away for a while. What can I experience here?"
            Moment.CREATE -> "Have I made space for a conversation with someone who seems available?"
            Moment.COURAGE -> "Am I avoiding a friendly hello because I might feel awkward?"
            Moment.LEARN -> "What did I learn by listening to someone?"
            Moment.CUSTOMER -> "Is there mutual interest in chai or a walk? Can I welcome either answer?"
            Moment.MOVE -> "Have I eaten, moved and taken time to rest?"
            Moment.CONNECT -> "Whose story did I listen to today? Is a follow-up welcome?"
            Moment.VALUES -> "Did I respect my own needs and other people’s space?"
            Moment.EVENING -> "What did I expect, what happened and what did I learn?"
            else -> moment.prompt
        }
        return when (moment) {
            Moment.MORNING -> "What can I test with one person today? Rehearse the hard part and choose a time."
            Moment.EVENING -> "What did I try, what happened and what is tomorrow’s first action?"
            else -> moment.prompt
        }
    }
}
