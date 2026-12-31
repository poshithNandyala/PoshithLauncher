package app.olauncher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import app.olauncher.R
import kotlin.math.ceil

/** Use the space left by the clock and bottom controls. Keep each tap area
 * close to the label so a swipe on the empty part of Home still opens search. */
class HomeShortcuts(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    private var rows = 1
    private var cellWidth = 0
    private var cellHeight = 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        val apps = children.filter { it.isVisible }.toList()
        if (apps.isEmpty()) return
        val density = resources.displayMetrics.density
        val available = (width - paddingLeft - paddingRight).coerceAtLeast(0)
        val dp48 = (48 * density).toInt()
        val padding = resources.getDimensionPixelSize(R.dimen.home_app_padding_vertical)
        val ideal = maxOf(dp48, (apps.first() as TextView).lineHeight + 2 * padding)
        val columns = ceil(apps.size.toDouble() / (height / dp48).coerceAtLeast(1)).toInt()
            .coerceIn(1, (available / (126 * density)).toInt().coerceAtLeast(1))
        rows = (apps.size + columns - 1) / columns
        cellHeight = minOf(ideal, height / rows)
        cellWidth = available / columns
        val maxWidth = (cellWidth - if (columns > 1) (10 * density).toInt() else 0).coerceAtLeast(0)
        apps.forEach { child ->
            child.measure(MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(cellHeight, MeasureSpec.EXACTLY))
            if (child.measuredWidth < dp48) {
                child.measure(MeasureSpec.makeMeasureSpec(minOf(maxWidth, dp48), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(cellHeight, MeasureSpec.EXACTLY))
            }
        }
    }

    // Layout uses physical coordinates after getAbsoluteGravity resolves START and END.
    @android.annotation.SuppressLint("RtlHardcoded")
    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val gap = height - rows * cellHeight
        val y = if (gravity and Gravity.VERTICAL_GRAVITY_MASK == Gravity.BOTTOM) gap else gap / 2
        val align = Gravity.getAbsoluteGravity(gravity, layoutDirection) and Gravity.HORIZONTAL_GRAVITY_MASK
        children.filter { it.isVisible }.forEachIndexed { index, child ->
            val space = cellWidth - child.measuredWidth
            val column = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - paddingRight - (index / rows + 1) * cellWidth
                else paddingLeft + (index / rows) * cellWidth
            val x = column + when (align) {
                Gravity.RIGHT -> space
                Gravity.CENTER_HORIZONTAL -> space / 2
                else -> 0
            }
            val top = y + (index % rows) * cellHeight
            child.layout(x, top, x + child.measuredWidth, top + cellHeight)
        }
    }
}
