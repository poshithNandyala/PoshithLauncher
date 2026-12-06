package app.olauncher.helper

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.TextView
import app.olauncher.R
import app.olauncher.data.Prefs

class MyAccessibilityService : AccessibilityService() {

    private var lastBlockAt = 0L
    private var cover: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private val removeCoverRunnable = Runnable { hideCover() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onServiceConnected() {
        instance = this
        Prefs(applicationContext).lockModeOn = true
        super.onServiceConnected()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hideCover()
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        try {
            when (event.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> blockIfNeeded(event.packageName?.toString())
                AccessibilityEvent.TYPE_VIEW_CLICKED -> handleLockTap(event)
            }
        } catch (e: Exception) {
            return
        }
    }

    // Deep focus: a blocked app is covered instantly (same frame as its window event, so its content
    // never shows), then replaced by the focus timer, which removes the cover once it is on screen.
    private fun blockIfNeeded(pkg: String?) {
        if (pkg == null || !DeepFocus.isActive(this) || DeepFocus.isAllowed(this, pkg)) return
        showCover()
        val now = SystemClock.elapsedRealtime()
        if (now - lastBlockAt < 300) return
        lastBlockAt = now
        DeepFocus.open(this)
    }

    private fun showCover() {
        handler.removeCallbacks(removeCoverRunnable)
        // Safety net: never leave the screen covered if the timer fails to open
        handler.postDelayed(removeCoverRunnable, 2500)
        if (cover != null) return
        val view = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(
                TextView(context).apply {
                    setText(R.string.deep_focus)
                    setTextColor(0x99FFFFFF.toInt())
                    letterSpacing = 0.3f
                    isAllCaps = true
                },
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        )
        try {
            getSystemService(WindowManager::class.java).addView(view, params)
            cover = view
        } catch (_: Exception) {
        }
    }

    fun hideCover() {
        handler.removeCallbacks(removeCoverRunnable)
        val view = cover ?: return
        cover = null
        try {
            getSystemService(WindowManager::class.java).removeView(view)
        } catch (_: Exception) {
        }
    }

    private fun handleLockTap(event: AccessibilityEvent) {
        if (event.packageName != packageName) return
        val source: AccessibilityNodeInfo = event.source ?: return
        if (source.className != "android.widget.FrameLayout") return
        if (source.contentDescription == getString(R.string.lock_layout_description)
            && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    }

    override fun onInterrupt() {

    }

    companion object {
        @Volatile
        var instance: MyAccessibilityService? = null
    }
}
