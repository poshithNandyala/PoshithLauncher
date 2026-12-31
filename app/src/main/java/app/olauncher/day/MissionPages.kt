package app.olauncher.day

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val pillars = listOf(
    "Work and money" to "Solve useful problems with a team. Earn enough for choice, family and travel.",
    "Body and attention" to "Sleep regularly, move, eat on time and choose how I use my phone.",
    "Relationships" to "Be present with my parents. Start conversations, follow up and repair misunderstandings.",
    "Meaning and values" to "Explore, contribute and keep promises with curiosity and integrity."
)

internal fun DayActivity.direction() = with(ui) {
    val values = book.latest(date, "keep.")
    heading("My direction", "Ten years   ·   ${date.year}–${date.year + 10}")
    note("Describe an ordinary day worth living. Values carry forward until you change them.")
    answer("keep.mission", "What am I building a life for?", PracticePlan.direction,
        values["keep.mission"] ?: PracticePlan.direction)
    pillars.forEachIndexed { i, (name, example) ->
        section(name)
        answer("keep.area$i", "What does a good day look like?", example, values["keep.area$i"].orEmpty())
        answer("keep.why$i", "Why does this matter to me?", "What would I feel or have time for?",
            values["keep.why$i"].orEmpty())
    }
    link("Estimate the cost of this life", "Separate monthly needs from experiments") { go(Page.MONEY) }
    link("Review my anti-vision and identity") { go(Page.RESET) }
    action("Done", true) { back() }
}

internal fun DayActivity.models() = with(ui) {
    heading("Role models", "Take one behaviour into the week")
    val values = book.latest(date, "keep.model")
    val models = listOf(
        Triple("Courage", "Goggins or someone who gets started despite reluctance",
            "When I keep putting off a task, I’ll make a ten-minute start."),
        Triple("Commercial judgement", "An operator who reached their first ten customers",
            "Before pricing a pilot, I’ll ask what the customer does now and what it costs."),
        Triple("Care", "Someone who listens and keeps their promises",
            "When a friend tells me about a problem, I’ll ask what kind of support would help.")
    )
    note("Choose people with relevant experience. What trade-offs, incentives or failures are missing from their story?")
    models.forEachIndexed { index, (quality, name, action) ->
        section(quality)
        val key = "keep.model$index"
        answer(key, "Who can I learn from?", name, values[key].orEmpty())
        answer("$key.test", "What behaviour will I try, and when?", action, values["$key.test"].orEmpty())
        ui.action("Try this today") {
            flush()
            val attempt = book.latest(date, "keep.model")["$key.test"].orEmpty().ifBlank { action }
            book.put(date, "trial", attempt)
            go(Page.EVIDENCE)
        }
    }
    action("Done", true) { back() }
}

internal fun DayActivity.offer() = with(ui) {
    val month = date.withDayOfMonth(1)
    val project = book.latest(date, "offer.", month)
    heading("One paid offer", date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)))
    note("Use a skill you have. Test one small service or a problem in an existing project. Keep this offer for the month and adjust it as you learn.")
    listOf(
        Triple("group", "Who has this problem?", "One group I can reach"),
        Triple("problem", "What happens today?", "Last time it happened, what did they try?"),
        Triple("pitch", "What exactly will I deliver, by when and for how much?", "A small software pilot with clear limits"),
        Triple("limit", "How much time and money can I risk?", "Time box and an affordable cap in ₹"),
        Triple("review", "When will I review? What would change my mind?", "A date and observable evidence")
    ).forEach { (key, question, hint) ->
        answer("offer.$key", question, hint, project["offer.$key"].orEmpty())
    }
    section("Today’s evidence")
    answer("problem", "What am I testing today?", "One question I can put to someone")
    answer("lesson", "What did someone say, try, pay for or decline?", "Include objections and commitments.")
    note("If an offer falls flat, check the problem, audience, delivery, trust and price. A reply is evidence to learn from.")
    link("Log an offer or a conversation") { switch(Page.MISSION, date) }
    if (date == LocalDate.now()) action("Start   ·   10 min", true) { startFocus(10) }
}

internal val expenses = listOf("living" to "Living costs", "family" to "Family commitments",
    "travel" to "Travel and experiences", "large" to "Larger purchases", "buffer" to "Buffer")

internal fun monthlyEstimate(values: Map<String, String>): Long? {
    val amounts = expenses.mapNotNull { (key, _) ->
        values["keep.cost.$key"]?.toLongOrNull()?.takeIf { it in 0..999_999_999_999L }
    }
    return if (amounts.isEmpty()) null else amounts.sum()
}

internal fun DayActivity.money() = with(ui) {
    val costs = book.latest(date, "keep.cost.")
    val month = date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
    heading("Money and freedom", month)
    note("Estimate a normal month using real prices. Enter monthly amounts in whole rupees, including what you’d set aside towards bigger plans. These estimates carry forward.")
    expenses.forEach { (key, name) ->
        answer("keep.cost.$key", name, "₹ per month", costs["keep.cost.$key"].orEmpty(), numeric = true)
    }
    action("Calculate my monthly estimate", true) { refresh() }
    monthlyEstimate(costs)?.let {
        val amount = java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN")).format(it)
        highlight("₹$amount per month   ·   Last calculation")
        note("Only entered amounts are counted. Update the figure when prices or plans change.")
    }
    section("Separate business budget")
    answer("keep.cost.experiment", "What can I afford to spend testing this offer?",
        "₹ outside the monthly estimate", costs["keep.cost.experiment"].orEmpty(), numeric = true)
    section("Monthly check")
    val monthStart = date.withDayOfMonth(1)
    val review = book.latest(date, "offer.money.", monthStart)
    answer("offer.money.review", "What did I earn, spend and keep this month?", "Use actual amounts.",
        review["offer.money.review"].orEmpty())
    answer("offer.money.plan", "What will I set aside next month, if anything?",
        "Choose a realistic amount after checking commitments.", review["offer.money.plan"].orEmpty())
    note("This is a planning note. The launcher cannot move money. Revisit your costs monthly.")
    section("What am I measuring?")
    note("Track sales and costs separately. Compare profit after costs, the estimated value of the company and what I personally own after debts.")
    answer("keep.cost.goal", "How big a business do I want to attempt?",
        "How does that fit the life I want?", costs["keep.cost.goal"].orEmpty())
    action("Done") { back() }
}
