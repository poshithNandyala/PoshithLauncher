package app.olauncher.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Toast
import android.annotation.SuppressLint
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.day.DayActivity
import app.olauncher.day.DayReminders
import app.olauncher.day.Page
import app.olauncher.databinding.ActivityFocusBinding
import app.olauncher.helper.DeepFocus
import app.olauncher.helper.MyAccessibilityService
import app.olauncher.helper.Quotes
import app.olauncher.helper.dpToPx
import app.olauncher.helper.showToast
import java.util.Date
import java.time.LocalDate

class FocusActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFocusBinding
    private val handler = Handler(Looper.getMainLooper())
    private var holdStartedAt = 0L
    private var prompt: DayReminders.InlinePrompt? = null

    // Emergency exit: the timer must be held continuously for focusExitHoldSeconds (min 60)
    private val holdTick = object : Runnable {
        override fun run() {
            val need = Prefs(this@FocusActivity).focusExitHoldSeconds * 1000L
            val left = need - (SystemClock.elapsedRealtime() - holdStartedAt)
            if (left <= 0) {
                cancelHold()
                DeepFocus.stop(this@FocusActivity)
                showToast(getString(R.string.focus_ended_early), Toast.LENGTH_LONG)
                finishFocus(false)
                return
            }
            binding.hint.text = getString(R.string.focus_holding, ((left + 999) / 1000).toInt())
            binding.hint.alpha = 1f
            handler.postDelayed(this, 250)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!render()) return
            handler.postDelayed(this, 1000 - System.currentTimeMillis() % 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFocusBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Back does nothing while focusing
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        initEmergencyExit()
        binding.pauseQuick.setOnClickListener { startActivity(DayActivity.intent(this, Page.CHOICE)) }
        binding.ideaQuick.setOnClickListener { startActivity(DayActivity.intent(this, Page.IDEA)) }
        binding.today.setOnClickListener {
            val target = DayReminders.onTimer()?.moment
            startActivity(if (target == null) DayActivity.intent(this)
                else DayReminders.open(this, target, LocalDate.now()))
        }
    }

    override fun onResume() {
        super.onResume()
        if (!DeepFocus.isActive(this)) {
            finishFocus(false)
            return
        }
        binding.endsAt.text = getString(
            R.string.focus_ends_at,
            DateFormat.getTimeFormat(this).format(Date(Prefs(this).focusEndTime))
        )
        populateApps()
        val quote = if (Prefs(this).showQuote) Quotes.current(this) else null
        binding.quote.visibility = if (quote == null) android.view.View.GONE else android.view.View.VISIBLE
        binding.quoteAuthor.visibility = binding.quote.visibility
        quote?.let {
            binding.quote.text = "“${it.text}”"
            binding.quoteAuthor.text = "— ${it.author}"
        }
        // Timer is up; drop the instant cover the blocker drew over the blocked app
        binding.root.post { MyAccessibilityService.instance?.hideCover() }
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        cancelHold()
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    // Returns false once the session is over
    private fun render(): Boolean {
        val remaining = DeepFocus.remainingMs(this)
        if (remaining <= 0) {
            finishFocus(true)
            return false
        }
        binding.timer.text = DeepFocus.formatRemaining(remaining)
        val current = DayReminders.onTimer()
        if (current != prompt) {
            prompt = current
            binding.today.text = current?.text ?: getString(R.string.day_focus)
        }
        val total = Prefs(this).sessionMinutes * 60_000L
        binding.progress.progress = (1000 - remaining * 1000 / total.coerceAtLeast(1)).toInt().coerceIn(0, 1000)
        return true
    }

    private fun populateApps() {
        binding.apps.removeAllViews()
        addApp(getString(R.string.phone)) { startActivity(Intent(Intent.ACTION_DIAL)) }
        DeepFocus.defaultSms(this)?.let { pkg -> addApp(getString(R.string.messages)) { launch(pkg) } }
        Prefs(this).focusApps.sorted().forEach { pkg ->
            val label = labelOf(pkg) ?: return@forEach
            addApp(label) { launch(pkg) }
        }
    }

    private fun labelOf(pkg: String): String? = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        null
    }

    private fun addApp(label: String, onClick: () -> Unit) {
        binding.apps.addView(TextView(this).apply {
            text = label
            setTextColor(0xDDFFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setPadding(24.dpToPx(), 12.dpToPx(), 24.dpToPx(), 12.dpToPx())
            setOnClickListener {
                try {
                    onClick()
                } catch (_: Exception) {
                    showToast(getString(R.string.unable_to_open_app))
                }
            }
        })
    }

    private fun launch(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) {
            showToast(getString(R.string.unable_to_open_app))
            return
        }
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun initEmergencyExit() {
        resetHint()
        binding.timer.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    holdStartedAt = SystemClock.elapsedRealtime()
                    binding.timer.alpha = 0.5f
                    // A still finger sends no input events, so stop the screen timing out mid-hold
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    handler.removeCallbacks(holdTick)
                    handler.post(holdTick)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancelHold()
            }
            true
        }
    }

    private fun cancelHold() {
        handler.removeCallbacks(holdTick)
        binding.timer.alpha = 1f
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        resetHint()
    }

    private fun resetHint() {
        binding.hint.text = getString(R.string.focus_hold_to_end, Prefs(this).focusExitHoldSeconds)
        binding.hint.alpha = 0.3f
    }

    private fun finishFocus(completed: Boolean) {
        if (completed) {
            DeepFocus.stop(this)
            showToast(getString(R.string.focus_done))
        }
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
