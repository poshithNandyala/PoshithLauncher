package app.olauncher.day

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Names are stable keys in the journal and in alarm settings. A routine block at
// the same time as a reflection shares its notification.
enum class Moment(
    val time: LocalTime,
    val title: String,
    val prompt: String,
    val resetPrompt: String? = null,
) {
    MORNING(LocalTime.of(7, 30), "Morning plan",
        "Get daylight. What will I put in someone’s hands today?",
        "Set aside 15–30 minutes. Which pattern am I ready to examine?"),
    BREAKFAST(LocalTime.of(8, 0), "Breakfast", "Eat before work. Could I share this meal with someone?"),
    BUILD(LocalTime.of(8, 30), "Business execution",
        "Make the smallest useful version of my offer. What can I show by 11?"),
    CREATE(LocalTime.of(11, 0), "Customer outreach",
        "Have I produced something, or have I only consumed information?",
        "What difficult step might my current task be helping me avoid?"),
    LUNCH(LocalTime.of(12, 30), "Lunch", "Pause for lunch and step away from the screen."),
    COURAGE(LocalTime.of(13, 30), "Job, freelance or college work",
        "What am I avoiding because of uncertainty or fear?",
        "What would the last two hours of my actions tell a stranger I care about?"),
    LEARN(LocalTime.of(15, 0), "Targeted learning",
        "Which specific customer problem needs research? Stop when I can test an answer."),
    CUSTOMER(LocalTime.of(15, 15), "Customer check",
        "Have I spoken to anyone who might actually pay for what I offer?",
        "Which future does my current choice make more likely?"),
    MOVE(LocalTime.of(17, 0), "Exercise or walk",
        "Am I taking care of my body today?",
        "What important need have I been brushing aside today?"),
    PEOPLE(LocalTime.of(18, 0), "Family, friends or content",
        "Spend time with someone or share one useful thing I learned by doing."),
    CONNECT(LocalTime.of(19, 30), "Connection",
        "Am I genuinely connecting with people or merely distracting myself?",
        "Where did protecting my image get in the way of being honest or connecting?"),
    DINNER(LocalTime.of(20, 0), "Dinner", "Put the phone away. Ask someone about their day and listen."),
    VALUES(LocalTime.of(21, 0), "Values",
        "Did I act on my values today or follow a temporary urge?",
        "When did I feel most engaged today? When did I feel most disconnected?"),
    EVENING(LocalTime.of(22, 15), "Evening review",
        "What did I actually accomplish? Choose tomorrow’s most important action.",
        "What kept me stuck? Name the pattern and turn today’s evidence into a plan."),
    WIND_DOWN(LocalTime.of(22, 30), "Wind down", "Put the phone away from the bed and start winding down."),
    SLEEP(LocalTime.of(23, 30), "Sleep", "Time to rest. Tomorrow’s plan can wait.");

    val isReflection get() = resetPrompt != null && this != MORNING && this != EVENING
    fun question(reset: Boolean) = if (reset) resetPrompt ?: prompt else prompt
}

enum class Rhythm(val label: String) {
    THREE("Three reflections"), SIX("Six reflections"), ROUTINE("Full routine");

    fun includes(moment: Moment): Boolean = when (this) {
        THREE -> moment in listOf(Moment.MORNING, Moment.CREATE, Moment.CUSTOMER, Moment.VALUES, Moment.EVENING)
        SIX -> moment.resetPrompt != null
        ROUTINE -> true
    }
}

data class Slot(val moment: Moment, val time: LocalTime, val enabled: Boolean)
data class Occurrence(val slot: Slot, val at: ZonedDateTime)

object DayPlan {
    val score = listOf(
        "Took a real business or career step",
        "Created or delivered something useful",
        "Chose my response to a difficult thought or urge",
        "Exercised, ate well or cared for my body",
        "Connected meaningfully with someone",
        "Reviewed my day and protected my sleep",
    )
    val journal = listOf(
        "What did I actually accomplish?",
        "Where did I get hooked by thoughts or urges?",
        "What uncomfortable action did I take?",
        "What did reality teach me today?",
        "What is tomorrow’s most important action?",
    )
    val firstWeek = listOf(
        "Pick one problem. Contact three potential customers.",
        "Ask about the last time they had this problem and what they did.",
        "Talk to more people. Write down complaints you hear twice.",
        "Turn one repeated problem into a simple offer with a price.",
        "Present the offer. Ask for a paid trial and listen to the answer.",
        "Build or deliver the smallest version someone can use.",
        "Review the evidence. Keep, change or drop the idea and say why.",
    )

    val metrics = listOf(
        Metric("talks", "Customer conversations", 10),
        Metric("offers", "Clear offers", 3),
        Metric("tests", "Business experiments", 1),
        Metric("buyers", "Paying customers", 1),
        Metric("pilots", "Paid pilots delivered", 1),
        Metric("exercise", "Exercise sessions", 12),
        Metric("posts", "Pieces published", 4),
        Metric("reviews", "Weekly reviews", 4),
    )

    // Evaluate wall time in the current zone for EACH date. Adding 24 hours would
    // drift across DST. Choose a single occurrence on a repeated local hour.
    fun next(slots: List<Slot>, now: ZonedDateTime, sentToday: Set<Moment> = emptySet()): Occurrence? =
        slots.asSequence().filter { it.enabled }.map { slot ->
            val today = now.toLocalDate()
            val at = today.atTime(slot.time).atZone(now.zone)
            val next = if (at.isAfter(now) && slot.moment !in sentToday) at
                else today.plusDays(1).atTime(slot.time).atZone(now.zone)
            Occurrence(slot, next)
        }.minByOrNull { it.at }

    fun isDue(slot: Slot, due: ZonedDateTime, now: ZonedDateTime, sent: Set<Moment>): Boolean =
        slot.enabled && slot.moment !in sent && due.toLocalDate() == now.toLocalDate() &&
            due == now.toLocalDate().atTime(slot.time).atZone(now.zone) &&
            !now.isBefore(due) && Duration.between(due, now) < Duration.ofHours(1)

    fun weekStart(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)
    fun weekEnd(date: LocalDate): LocalDate = date.with(DayOfWeek.SUNDAY)
    fun experimentDay(start: LocalDate?, date: LocalDate): Int? =
        start?.let { (date.toEpochDay() - it.toEpochDay()).toInt().takeIf(firstWeek.indices::contains) }

    fun monthlyTotal(rows: Map<LocalDate, Map<String, String>>, month: YearMonth, metric: Metric) =
        rows.filterKeys { YearMonth.from(it) == month }.values.sumOf { it[metric.key]?.toIntOrNull() ?: 0 }

    fun scoreFor(answers: Map<String, String>) = score.indices.count { answers["score$it"] == "1" }

    fun priorities(today: Map<String, String>, yesterday: Map<String, String>): List<String> =
        (0..2).map { today["action$it"] ?: yesterday["next$it"].orEmpty() }
}

data class Metric(val key: String, val label: String, val target: Int)

internal fun LocalTime.label(): String = format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
internal fun LocalDate.label(): String = format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH))
