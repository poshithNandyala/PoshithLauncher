package app.olauncher.day

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.widget.doAfterTextChanged
import app.olauncher.R
import java.util.Locale
import kotlin.math.roundToInt

/** Shared typography and quiet, unboxed controls for the daily plan. */
internal class DayViews(context: Context) : LinearLayout(context) {
    val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val paper = context.getColor(R.color.day_paper)
    val ink = context.getColor(R.color.day_ink)
    val muted = context.getColor(R.color.day_muted)
    private val line = context.getColor(R.color.day_line)
    private val ripple = if (dark) 0x1EFFFFFF else 0x13000000
    val edge = dp(if (resources.configuration.screenWidthDp < 360) 20 else 26)
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()

    init {
        orientation = VERTICAL
        setPadding(edge, dp(2), edge, dp(36))
    }

    private fun View.press(click: () -> Unit) {
        background = RippleDrawable(ColorStateList.valueOf(ripple), null, Color.WHITE.toDrawable())
        isFocusable = true
        setOnClickListener { click() }
    }

    fun text(value: String, size: Float = 16f, tint: Int = ink, medium: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(tint)
            typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
            setLineSpacing(dp(2).toFloat(), 1f)
            gravity = Gravity.CENTER_VERTICAL
        }

    fun bar() = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun tool(title: String, selected: Boolean = false, align: Int = Gravity.CENTER, click: () -> Unit) =
        text(title, 14f, if (selected) ink else muted, selected).apply {
            gravity = align or Gravity.CENTER_VERTICAL
            minHeight = dp(52)
            setPadding(0, dp(6), 0, dp(6))
            isSelected = selected
            if (selected) {
                val mark = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(ink)
                    setSize(dp(4), dp(4))
                }
                // Match the space below the label so selecting a tab never moves its text.
                setCompoundDrawablesWithIntrinsicBounds(null, null, null, mark)
                compoundDrawablePadding = dp(4)
                setPadding(0, dp(14), 0, dp(6))
            }
            press(click)
        }

    private fun label(value: String) = text(value.uppercase(Locale.ENGLISH), 11.5f, muted, true).apply {
        letterSpacing = 0.13f
    }

    private fun title(value: String, size: Float) = text(value, size).apply {
        typeface = Typeface.SERIF
        letterSpacing = -0.018f
        setLineSpacing(0f, 1.06f)
        ViewCompat.setAccessibilityHeading(this, true)
    }

    fun heading(title: String, overline: String) {
        section(overline)
        addView(this.title(title, 33f).apply { setPadding(0, 0, 0, dp(14)) })
    }

    fun section(value: String) {
        addView(label(value).apply {
            setPadding(0, dp(26), 0, dp(9))
            ViewCompat.setAccessibilityHeading(this, true)
        })
    }

    fun note(value: String) {
        addView(text(value, 15f, muted).apply { setPadding(0, dp(3), 0, dp(11)) })
    }

    fun feature(label: String, value: String, cta: String, click: () -> Unit) {
        val lead = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(0, dp(24), 0, dp(18))
            press(click)
        }
        lead.addView(this.label(label))
        val size = when {
            value.length > 115 -> 23f
            value.length > 68 -> 25f
            value.length > 32 -> 28f
            else -> 33f
        }
        lead.addView(title(value, size).apply {
            maxLines = 6
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(12), 0, dp(15))
        })
        lead.addView(text("$cta    →", 15f, ink, true))
        addView(lead)
    }

    fun pair(first: String, second: String, left: () -> Unit, right: () -> Unit) {
        val row = bar()
        fun item(label: String, align: Int, click: () -> Unit) = text(label, 15f, ink, true).apply {
            gravity = align or Gravity.CENTER_VERTICAL
            minHeight = dp(56)
            setPadding(0, dp(8), 0, dp(8))
            press(click)
        }
        row.addView(item(first, Gravity.START, left), LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(12) })
        row.addView(item(second, Gravity.END, right), LayoutParams(0, WRAP_CONTENT, 1f))
        divider()
        addView(row)
        divider()
    }

    fun highlight(value: String, click: (() -> Unit)? = null) {
        addView(text(value, 20f).apply {
            typeface = Typeface.SERIF
            setPadding(0, dp(8), 0, dp(17))
            if (click != null) {
                minHeight = dp(48)
                press(click)
            }
        })
    }

    fun action(value: String, primary: Boolean = false, click: () -> Unit) {
        val row = bar().apply {
            minimumHeight = dp(56)
            press(click)
        }
        row.addView(text(value, if (primary) 18f else 16f, ink, primary).apply {
            setPadding(0, dp(12), dp(10), dp(12))
        }, LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(text(if (primary) "→" else "›", 22f, if (primary) ink else muted))
        addView(row, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(6) })
        divider()
    }

    fun link(title: String, detail: String = "", tail: String = "›", click: () -> Unit) {
        val row = bar().apply {
            minimumHeight = dp(56)
            setPadding(0, dp(11), 0, dp(11))
            press(click = click)
        }
        val left = LinearLayout(context).apply { orientation = VERTICAL }
        left.addView(text(title, 17f, ink))
        if (detail.isNotEmpty()) left.addView(text(detail, 14f, muted).apply {
            setPadding(0, dp(3), dp(8), 0)
        })
        row.addView(left, LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(text(tail, if (tail == "›") 22f else 14f, muted).apply {
            setPadding(dp(10), 0, dp(4), 0)
        })
        addView(row)
        divider()
    }

    private fun divider() {
        addView(View(context).apply { setBackgroundColor(line) }, LayoutParams(MATCH_PARENT, 1))
    }

    fun progress(current: Int, total: Int) {
        val bar = bar()
        repeat(total) { index ->
            bar.addView(View(context).apply { setBackgroundColor(if (index < current) ink else line) },
                LayoutParams(0, dp(2), 1f).apply { if (index < total - 1) marginEnd = dp(5) })
        }
        addView(bar, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(10) })
    }

    fun check(value: String, checked: Boolean, save: (Boolean) -> Unit) {
        addView(CheckBox(context).apply {
            text = value
            textSize = 16f
            setTextColor(if (checked) muted else ink)
            buttonTintList = null
            setButtonDrawable(R.drawable.day_check)
            minHeight = dp(52)
            setPadding(dp(14), dp(8), 0, dp(8))
            isChecked = checked
            setOnCheckedChangeListener { _, state -> save(state) }
        })
    }

    fun field(question: String, value: String, hintText: String, numeric: Boolean = false, save: (String) -> Unit) {
        val fieldId = View.generateViewId()
        addView(text(question, 17f, ink, true).apply {
            labelFor = fieldId
            setPadding(0, dp(15), 0, dp(8))
        })
        addView(EditText(context).apply {
            id = fieldId
            isSaveEnabled = false
            if (Build.VERSION.SDK_INT >= 26) {
                importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO
                imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            }
            inputType = if (numeric) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            filters = arrayOf(InputFilter.LengthFilter(if (numeric) 12 else 2000))
            typeface = Typeface.DEFAULT
            textSize = 16f
            minHeight = dp(54)
            setTextColor(ink)
            setHintTextColor(muted)
            background = null
            setPadding(0, dp(8), 0, dp(12))
            hint = hintText
            setText(value)
            doAfterTextChanged { save(it.toString()) }
        })
        divider()
    }

    fun counter(label: String, current: Int, total: Int, target: Int, adjust: (Int) -> Unit) {
        val row = bar()
        val left = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(0, dp(12), 0, dp(12))
            addView(text(label, 16f, ink, true))
            addView(text("$total / $target this month", 14f, muted))
        }
        row.addView(left, LayoutParams(0, WRAP_CONTENT, 1f))
        fun step(delta: Int) = text(if (delta < 0) "−" else "+", 22f, ink).apply {
            gravity = Gravity.CENTER
            contentDescription = (if (delta < 0) "Remove " else "Add ") + label
            press { adjust(delta) }
            isEnabled = current + delta >= 0
            alpha = if (isEnabled) 1f else .4f
        }
        row.addView(step(-1), LayoutParams(dp(48), dp(48)))
        row.addView(text(current.toString(), 16f).apply { gravity = Gravity.CENTER },
            LayoutParams(dp(36), WRAP_CONTENT))
        row.addView(step(1), LayoutParams(dp(48), dp(48)))
        addView(row)
        divider()
    }
}
