package app.olauncher.day

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowCompat
import app.olauncher.data.Prefs
import app.olauncher.helper.DeepFocus
import app.olauncher.helper.hideKeyboard
import app.olauncher.helper.showToast
import java.time.LocalDate

internal enum class Page(val title: String) {
    TODAY("Today"), PRACTICE("Practice"), MISSION("Mission"), RESET("Reset"), HISTORY("History"),
    REHEARSE("Rehearse"), BELIEFS("Test a thought"), EVIDENCE("Evidence"), IDEA("Ideas"),
    DIRECTION("Direction"), MODELS("Role models"), MONEY("Money"), OFFER("Offer"),
    MORNING("Morning plan"), CHECK("Check-in"), CHOICE("Choice point"),
    EVENING("Evening review"), WEEK("Weekly review"), EXCAVATION("Morning reset"),
    SYNTHESIS("Evening synthesis"), REMINDERS("Alerts"), ROUTINE("Daily routine")
}

class DayActivity : AppCompatActivity() {
    internal val book by lazy { DayBook.get(this) }
    internal val settings by lazy { DaySettings(this) }
    internal var date: LocalDate = LocalDate.now()
    internal var moment = Moment.CREATE
    internal lateinit var answers: Map<String, String>
    internal lateinit var ui: DayViews
    internal val photos = ScenePhotos(this)
    private lateinit var scroll: ScrollView
    private var page = Page.TODAY
    private val parents = mutableListOf<Pair<Page, Int>>()
    private var openedOn = LocalDate.now()
    private val tabs = listOf(Page.TODAY, Page.PRACTICE, Page.MISSION, Page.HISTORY)
    private var firstResume = true
    private var direct: Page? = null
    internal val social get() = answers["reset"] != "1" && PracticePlan.social(date, answers["scene"])
    internal val scene get() = PracticePlan.scene(date, answers["scene"])
    internal fun suggestion() = PracticePlan.suggested(date, answers["scene"],
        DayPlan.experimentDay(settings.experimentStart, date))
    private val handler = Handler(Looper.getMainLooper())
    private val edits = mutableMapOf<String, String>()
    private val write = Runnable { flush() }
    private val updateTime = object : Runnable {
        override fun run() {
            if (page in tabs && openedOn != LocalDate.now()) switch(Page.TODAY)
            else if (page == Page.TODAY || page == Page.REMINDERS || page == Page.ROUTINE) refresh()
            handler.postDelayed(this, 60_000 - System.currentTimeMillis() % 60_000)
        }
    }

    internal val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) enableReminders()
        else {
            showToast("Reminders need notification permission. Your plan still works offline.")
            refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(Prefs(this).appTheme)
        super.onCreate(savedInstanceState)
        photos.pending = savedInstanceState?.getString("pendingPhoto")
        // Revoking precise alarm access kills the process and cancels precise alarms.
        if (settings.enabled) DayReminders.schedule(this)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = back()
        })
        if (savedInstanceState == null) open(intent)
        else {
            page = Page.valueOf(savedInstanceState.getString("page")!!)
            direct = savedInstanceState.getString("direct")?.let(Page::valueOf)
            date = LocalDate.parse(savedInstanceState.getString("date"))
            openedOn = LocalDate.parse(savedInstanceState.getString("opened"))
            moment = Moment.valueOf(savedInstanceState.getString("moment")!!)
            savedInstanceState.getStringArrayList("parents")?.forEach {
                parents.add(Page.valueOf(it.substringBefore('/')) to it.substringAfter('/').toInt())
            }
            render(savedInstanceState.getInt("scroll"))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        flush()
        outState.putString("date", date.toString())
        outState.putString("opened", openedOn.toString())
        outState.putString("page", page.name)
        outState.putString("direct", direct?.name)
        outState.putString("moment", moment.name)
        outState.putString("pendingPhoto", photos.pending)
        outState.putInt("scroll", scroll.scrollY)
        outState.putStringArrayList("parents", ArrayList(parents.map { "${it.first}/${it.second}" }))
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        // Keep an unfinished form attached to its original day across midnight.
        if (openedOn != LocalDate.now() && page in tabs) switch(Page.TODAY)
        else if (!firstResume && (page == Page.REMINDERS || page == Page.TODAY)) refresh()
        firstResume = false
        handler.postDelayed(updateTime, 60_000 - System.currentTimeMillis() % 60_000)
    }

    override fun onPause() {
        handler.removeCallbacks(updateTime)
        flush()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        open(intent)
    }

    private fun open(intent: Intent) {
        flush()
        parents.clear()
        openedOn = LocalDate.now()
        date = openedOn
        direct = Page.entries.find { it.name == intent.getStringExtra("page") }
        val target = Moment.entries.find { it.name == intent.getStringExtra(DayReminders.OPEN) }
        if (target != null && intent.getStringExtra(DayReminders.DATE) == date.toString()) {
            DayReminders.dismiss(this)
            parents.add(Page.TODAY to 0)
            moment = target
            page = pageFor(target, book.day(date)["reset"] == "1")
        } else {
            page = if (intent.getBooleanExtra("settings", false)) Page.REMINDERS else direct ?: Page.TODAY
        }
        render()
    }

    private fun pageFor(target: Moment, reset: Boolean): Page = when {
        target == Moment.MORNING -> if (reset) Page.EXCAVATION else Page.MORNING
        target == Moment.EVENING -> if (reset) Page.SYNTHESIS else Page.EVENING
        target.isReflection -> Page.CHECK
        else -> Page.ROUTINE
    }

    internal fun showMoment(target: Moment) {
        if (date == LocalDate.now() && DayReminders.onTimer()?.moment == target) DayReminders.dismiss(this)
        moment = target
        go(pageFor(target, answers["reset"] == "1"))
    }

    internal fun go(target: Page) {
        parents.add(page to scroll.scrollY)
        page = target
        render()
    }

    internal fun switch(target: Page, day: LocalDate = LocalDate.now()) {
        flush()
        direct = null
        date = day
        openedOn = LocalDate.now()
        parents.clear()
        page = target
        render()
    }

    internal fun back() {
        if (parents.isEmpty()) {
            if (page == direct || page == Page.TODAY && date == LocalDate.now()) closeDay()
            else switch(Page.TODAY)
        } else {
            val (previous, y) = parents.removeAt(parents.lastIndex)
            if (previous in tabs && openedOn != LocalDate.now()) switch(Page.TODAY)
            else {
                page = previous
                render(y)
            }
        }
    }

    private fun closeDay() {
        if (DeepFocus.isActive(this)) DeepFocus.open(this)
        finish()
    }

    // Debounce writing while typing. Flush before navigating, backgrounding or
    // changing day so a draft never moves to a different date.
    internal fun answer(key: String, question: String, hint: String = "A few words are enough",
                        initial: String = "", numeric: Boolean = false) {
        ui.field(question, answers[key] ?: initial, hint, numeric) {
            edits[key] = it
            handler.removeCallbacks(write)
            handler.postDelayed(write, 350)
        }
    }

    internal fun flush() {
        handler.removeCallbacks(write)
        edits.forEach { (key, value) -> book.put(date, key, value) }
        edits.clear()
    }

    internal fun save(key: String, value: String) {
        book.put(date, key, value)
        refresh()
    }

    internal fun startFocus(minutes: Int) {
        flush()
        if (DeepFocus.isActive(this)) DeepFocus.open(this)
        else startActivity(DeepFocus.begin(this, minutes))
    }

    internal fun enableReminders() {
        settings.enabled = true
        DayReminders.schedule(this)
        refresh()
    }

    internal fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else enableReminders()
    }

    internal fun refresh(top: Boolean = false) = render(if (top) 0 else scroll.scrollY)

    private fun render(y: Int = 0) {
        flush()
        currentFocus?.hideKeyboard()
        ui = DayViews(this)
        answers = book.day(date)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ui.paper)
            fitsSystemWindows = true
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val width = if (resources.configuration.screenWidthDp > 620)
            (620 * resources.displayMetrics.density).toInt() else MATCH_PARENT
        val top = ui.bar().apply { setPadding(ui.edge, 0, ui.edge, 0) }
        val atHome = parents.isEmpty() && date == LocalDate.now() && (page == Page.TODAY || page == direct)
        top.addView(ui.tool(if (atHome) "Done" else "‹  Back", align = Gravity.START) {
            if (atHome) closeDay() else back()
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        top.addView(ui.text(date.label(), 13f, ui.muted).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 2f))
        val right = if (page == Page.REMINDERS) ui.tool("Today", align = Gravity.END) { switch(Page.TODAY) }
            else ui.tool("Alerts", align = Gravity.END) { go(Page.REMINDERS) }
        top.addView(right, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        root.addView(top, LinearLayout.LayoutParams(width, WRAP_CONTENT))
        scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(ui, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        root.addView(scroll, LinearLayout.LayoutParams(width, 0, 1f))
        if (date != LocalDate.now() && page != Page.HISTORY) {
            ui.action("Viewing ${date.label()}  ·  Return to today") { switch(Page.TODAY) }
        }
        when (page) {
            Page.TODAY -> today()
            Page.PRACTICE -> practice()
            Page.REHEARSE -> rehearse()
            Page.BELIEFS -> beliefs()
            Page.EVIDENCE -> evidence()
            Page.IDEA -> ideas()
            Page.DIRECTION -> direction()
            Page.MODELS -> models()
            Page.MONEY -> money()
            Page.OFFER -> offer()
            Page.MORNING -> morning()
            Page.CHECK -> checkIn()
            Page.EVENING -> evening()
            Page.CHOICE -> choice()
            Page.MISSION -> mission()
            Page.WEEK -> weekly()
            Page.RESET -> reset()
            Page.EXCAVATION -> excavation()
            Page.SYNTHESIS -> synthesis()
            Page.HISTORY -> history()
            Page.REMINDERS -> reminders()
            Page.ROUTINE -> routine()
        }
        if (page in tabs && (date == LocalDate.now() || page == Page.HISTORY)) {
            val nav = ui.bar()
            val inset = (8 * resources.displayMetrics.density).toInt()
            nav.setPadding(inset, inset / 2, inset, inset)
            tabs.forEach { tab ->
                nav.addView(ui.tool(tab.title, page == tab) { switch(tab) },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            }
            root.addView(nav, LinearLayout.LayoutParams(width, WRAP_CONTENT))
        }
        setContentView(root)
        WindowCompat.getInsetsController(window, root).apply {
            isAppearanceLightStatusBars = !ui.dark
            isAppearanceLightNavigationBars = !ui.dark
        }
        val current = scroll
        current.post { current.scrollTo(0, y) }
    }

    companion object {
        internal fun intent(context: Context, page: Page): Intent =
            Intent(context, DayActivity::class.java).putExtra("page", page.name)

        fun intent(context: Context, settings: Boolean = false): Intent =
            Intent(context, DayActivity::class.java).putExtra("settings", settings)
    }
}
