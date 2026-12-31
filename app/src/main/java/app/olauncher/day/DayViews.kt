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
import androidx.core.view.ViewCompat
import androidx.core.graphics.toColorInt
import androidx.core.widget.doAfterTextChanged
import java.util.Locale
import kotlin.math.roundToInt

/** The same text-first layout as the launcher, with a quiet accent for actions. */
internal class DayViews(context: Context) : LinearLayout(context) {
    val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val paper = color("#F9FAF7", "#101816")
    val ink = color("#142C28", "#F1F6F3")
    val muted = color("#48605B", "#B0C4BF")
    val accent = color("#076959", "#87E3CA")
    val surface = color("#DCF1E9", "#1B3832")
    private val honey = color("#7D4513", "#F4C385")
    private val sand = color("#FFF0D8", "#3B2F23")
    private val line = color("#DCE3DE", "#2D3832")
    private val faint = color("#EFF1ED", "#1B211D")
    private val ripple = color("#16003320", "#22FFFFFF")
    private fun color(light: String, night: String) = (if (dark) night else light).toColorInt()
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()

    init {
        orientation = VERTICAL
        val edge = dp(if (resources.configuration.screenWidthDp < 360) 16 else 22)
        setPadding(edge, dp(2), edge, dp(36))
    }

    private fun rounded(fill: Int, radius: Int = 12) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
    }

    private fun View.press(fill: Int = Color.TRANSPARENT, click: () -> Unit) {
        background = RippleDrawable(ColorStateList.valueOf(ripple), rounded(fill), rounded(Color.WHITE))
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

    fun tool(title: String, selected: Boolean = false, click: () -> Unit) =
        text(title, 14f, if (selected) accent else muted, true).apply {
            gravity = Gravity.CENTER
            minHeight = dp(50)
            setPadding(dp(2), dp(4), dp(2), dp(4))
            isSelected = selected
            press(if (selected) surface else Color.TRANSPARENT, click)
        }

    fun heading(title: String, overline: String) {
        section(overline)
        addView(text(title, 32f).apply {
            typeface = Typeface.SERIF
            setPadding(0, 0, 0, dp(10))
            ViewCompat.setAccessibilityHeading(this, true)
        })
    }

    fun section(value: String) {
        addView(text(value.uppercase(Locale.ENGLISH), 12f, accent, true).apply {
            letterSpacing = 0.10f
            setPadding(0, dp(22), 0, dp(7))
            ViewCompat.setAccessibilityHeading(this, true)
        })
    }

    fun note(value: String) {
        addView(text(value, 15f, muted).apply { setPadding(0, dp(2), 0, dp(10)) })
    }

    fun feature(label: String, value: String, cta: String, click: () -> Unit) {
        val card = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(20), dp(17), dp(20), dp(17))
            val shape = rounded(0, 22).apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf("#105D52".toColorInt(), "#123C38".toColorInt())
            }
            background = RippleDrawable(ColorStateList.valueOf("#29FFFFFF".toColorInt()), shape, null)
            isFocusable = true
            setOnClickListener { click() }
        }
        card.addView(text(label.uppercase(Locale.ENGLISH), 12f, "#FFDBA3".toColorInt(), true).apply {
            letterSpacing = 0.09f
        })
        card.addView(text(value, 21f, Color.WHITE).apply {
            typeface = Typeface.SERIF
            maxLines = 5
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(8), 0, dp(12))
        })
        card.addView(text("$cta   →", 15f, "#AAF4DD".toColorInt(), true))
        addView(card, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
    }

    fun pair(first: String, second: String, left: () -> Unit, right: () -> Unit) {
        val row = bar()
        fun item(label: String, warm: Boolean, click: () -> Unit) =
            text(label, 15f, if (warm) honey else accent, true).apply {
                gravity = Gravity.CENTER
                minHeight = dp(50)
                setPadding(dp(6), dp(8), dp(6), dp(8))
                press(if (warm) sand else surface, click)
            }
        row.addView(item(first, false, left), LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        row.addView(item(second, true, right), LayoutParams(0, WRAP_CONTENT, 1f))
        addView(row, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(10) })
    }

    fun highlight(value: String, click: (() -> Unit)? = null) {
        addView(text(value, 19f).apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            if (click == null) background = rounded(surface) else press(surface, click)
        }, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(8) })
    }

    fun action(value: String, primary: Boolean = false, click: () -> Unit) {
        addView(text(value, 16f, if (primary) paper else accent, true).apply {
            gravity = Gravity.CENTER
            minHeight = dp(50)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            press(if (primary) accent else surface, click)
        }, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
    }

    fun link(title: String, detail: String = "", tail: String = "›", click: () -> Unit) {
        val row = bar().apply {
            minimumHeight = dp(56)
            setPadding(0, dp(11), 0, dp(11))
            press(click = click)
        }
        val left = LinearLayout(context).apply { orientation = VERTICAL }
        left.addView(text(title, 17f, ink, true))
        if (detail.isNotEmpty()) left.addView(text(detail, 14f, muted).apply {
            setPadding(0, dp(3), dp(8), 0)
        })
        row.addView(left, LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(text(tail, if (tail == "›") 23f else 14f, accent, true).apply {
            setPadding(dp(10), 0, dp(4), 0)
        })
        addView(row)
        divider()
    }

    private fun divider() {
        addView(View(context).apply { setBackgroundColor(line) }, LayoutParams(MATCH_PARENT, dp(1)))
    }

    fun progress(current: Int, total: Int) {
        val bar = bar()
        repeat(total) { index ->
            bar.addView(View(context).apply { background = rounded(if (index < current) accent else line) },
                LayoutParams(0, dp(5), 1f).apply { marginEnd = dp(4) })
        }
        addView(bar, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(10) })
    }

    fun check(value: String, checked: Boolean, save: (Boolean) -> Unit) {
        addView(CheckBox(context).apply {
            text = value
            textSize = 16f
            setTextColor(ink)
            buttonTintList = ColorStateList.valueOf(accent)
            minHeight = dp(52)
            setPadding(dp(10), dp(8), 0, dp(8))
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
            background = rounded(faint)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            hint = hintText
            setText(value)
            doAfterTextChanged { save(it.toString()) }
        })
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
        fun step(delta: Int) = text(if (delta < 0) "−" else "+", 22f, accent).apply {
            gravity = Gravity.CENTER
            contentDescription = (if (delta < 0) "Remove " else "Add ") + label
            press(surface) { adjust(delta) }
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
