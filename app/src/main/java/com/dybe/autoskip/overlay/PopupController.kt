package com.dybe.autoskip.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.dybe.autoskip.models.PopupAppearanceSettings
import com.dybe.autoskip.services.ServiceState
import com.dybe.autoskip.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * PopupController — Floating WindowManager overlay controller.
 *
 * Layout (compact pill):  ║ AutoSkip | ⏻ | ✕
 *   ║  = Drag handle (touch-drag to move the entire popup)
 *   ⏻  = Power button — toggle AutoSkip ON/OFF
 *   ✕  = Close button — hide popup & stop automation
 *
 * Requires android.permission.SYSTEM_ALERT_WINDOW (Display over other apps).
 * Must be called from a long-lived context (e.g., AutoSkipService).
 *
 * Saves/restores popup position via SharedPreferences so the popup remembers
 * its last location between sessions.
 *
 * Colors and scale are driven by [AppSettings.popupSettings] so user customizations
 * are reflected immediately without recreating the window.
 */
class PopupController(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var popupView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val observeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var activeObserveJob: Job? = null
    private var appearanceObserveJob: Job? = null

    // Saved position
    private val prefs = context.getSharedPreferences("popup_position", Context.MODE_PRIVATE)

    companion object {
        private const val PREF_X = "popup_x"
        private const val PREF_Y = "popup_y"
        private const val DEFAULT_X = 0
        private const val DEFAULT_Y = 200
    }

    // dp → px helper (unscaled — scaling applied by caller via appearance.scale)
    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value.toFloat(),
            context.resources.displayMetrics
        ).toInt()

    // ── Public API ──────────────────────────────────────────────────────────

    fun show() {
        mainHandler.post {
            if (popupView != null) return@post  // Already showing — no duplicate windows
            createAndAddView()
            ServiceState.setPopupVisible(true)
        }
    }

    fun hide() {
        mainHandler.post {
            activeObserveJob?.cancel()
            activeObserveJob = null
            appearanceObserveJob?.cancel()
            appearanceObserveJob = null
            popupView?.let { view ->
                try {
                    windowManager.removeView(view)
                } catch (_: Exception) {}
                popupView = null
            }
            layoutParams = null
            ServiceState.setPopupVisible(false)
        }
    }

    fun destroy() {
        hide()
        observeScope.cancel()
    }

    // ── Private — View Construction ─────────────────────────────────────────

    private fun createAndAddView() {
        val appearance = AppSettings.popupSettings.value
        val view = buildPopupView(appearance)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt(PREF_X, DEFAULT_X)
            y = prefs.getInt(PREF_Y, DEFAULT_Y)
        }

        try {
            windowManager.addView(view, params)
            popupView = view
            layoutParams = params

            // Start observing active state to update power button color
            startObservingState()
            // Start observing appearance settings to update colors/scale live
            startObservingAppearance()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun buildPopupView(appearance: PopupAppearanceSettings): View {
        val s = appearance.scale  // scale factor

        // ── Outer pill container ──────────────────────────────────────────
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                (dp(10) * s).toInt(),
                (dp(6) * s).toInt(),
                (dp(10) * s).toInt(),
                (dp(6) * s).toInt()
            )

            // Rounded pill background via GradientDrawable
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = (dp(24) * s)
                setColor(appearance.backgroundColor)
            }
            background = bg
            elevation = (dp(8) * s)
        }

        // ── Drag handle (║) ───────────────────────────────────────────────
        val dragHandle = TextView(context).apply {
            text = "║"
            // Show handle at ~80% opacity of text color
            setTextColor(blendAlpha(appearance.textColor, 0.8f))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * s)
            setPadding((dp(4) * s).toInt(), (dp(4) * s).toInt(), (dp(8) * s).toInt(), (dp(4) * s).toInt())
            minWidth = (dp(36) * s).toInt()
            gravity = Gravity.CENTER
        }

        // ── "AutoSkip" label ─────────────────────────────────────────────
        val label = TextView(context).apply {
            text = "AutoSkip"
            setTextColor(appearance.textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * s)
            setPadding(0, (dp(2) * s).toInt(), (dp(8) * s).toInt(), (dp(2) * s).toInt())
            gravity = Gravity.CENTER_VERTICAL
        }

        // ── Divider ───────────────────────────────────────────────────────
        val divider = View(context).apply {
            setBackgroundColor(appearance.dividerColor)
            layoutParams = LinearLayout.LayoutParams(dp(1), (dp(24) * s).toInt()).apply {
                setMargins(0, 0, (dp(8) * s).toInt(), 0)
            }
        }

        // ── Power button ─────────────────────────────────────────────────
        val powerBtn = ImageButton(context).apply {
            setImageResource(android.R.drawable.ic_lock_power_off)
            setColorFilter(appearance.powerDisabledColor)
            background = null
            setPadding(
                (dp(6) * s).toInt(), (dp(6) * s).toInt(),
                (dp(6) * s).toInt(), (dp(6) * s).toInt()
            )
            minimumWidth = (dp(40) * s).toInt()
            minimumHeight = (dp(40) * s).toInt()
            contentDescription = "Toggle AutoSkip"
        }

        // ── Divider 2 ─────────────────────────────────────────────────────
        val divider2 = View(context).apply {
            setBackgroundColor(appearance.dividerColor)
            layoutParams = LinearLayout.LayoutParams(dp(1), (dp(24) * s).toInt()).apply {
                setMargins((dp(8) * s).toInt(), 0, (dp(8) * s).toInt(), 0)
            }
        }

        // ── Close button ─────────────────────────────────────────────────
        val closeBtn = ImageButton(context).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(appearance.closeColor)
            background = null
            setPadding(
                (dp(6) * s).toInt(), (dp(6) * s).toInt(),
                (dp(6) * s).toInt(), (dp(6) * s).toInt()
            )
            minimumWidth = (dp(40) * s).toInt()
            minimumHeight = (dp(40) * s).toInt()
            contentDescription = "Close AutoSkip popup"
        }

        // ── Assemble layout ───────────────────────────────────────────────
        container.addView(dragHandle)
        container.addView(label)
        container.addView(divider)
        container.addView(powerBtn)
        container.addView(divider2)
        container.addView(closeBtn)

        // ── Touch: drag handle moves the popup ───────────────────────────
        var dragStartX = 0f
        var dragStartY = 0f
        var initialWinX = 0
        var initialWinY = 0
        var isDragging = false
        val touchSlop = 8 * context.resources.displayMetrics.density

        dragHandle.setOnTouchListener { _, event ->
            val params = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartX = event.rawX
                    dragStartY = event.rawY
                    initialWinX = params.x
                    initialWinY = params.y
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - dragStartX
                    val dy = event.rawY - dragStartY
                    if (!isDragging && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = (initialWinX + dx).toInt()
                        params.y = (initialWinY + dy).toInt()
                        try {
                            popupView?.let { windowManager.updateViewLayout(it, params) }
                        } catch (_: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        // Persist final position
                        prefs.edit()
                            .putInt(PREF_X, params.x)
                            .putInt(PREF_Y, params.y)
                            .apply()
                    }
                    isDragging = false
                    true
                }
                else -> false
            }
        }

        // ── Power button: toggle automation pause ─────────────────────────
        powerBtn.setOnClickListener {
            ServiceState.setAutomationPaused(!ServiceState.isAutomationPaused.value)
        }

        // ── Close button: hide popup & stop automation ────────────────────
        closeBtn.setOnClickListener {
            ServiceState.setServiceActive(false)
            hide()
        }

        // Store power button reference to update it from state observer
        container.tag = powerBtn

        return container
    }

    // ── State Observer (automation paused/active) ────────────────────────────

    private fun startObservingState() {
        activeObserveJob?.cancel()
        activeObserveJob = observeScope.launch {
            ServiceState.isAutomationPaused.collectLatest { paused ->
                mainHandler.post {
                    updatePowerButtonState(!paused) // active = !paused
                }
            }
        }
    }

    private fun updatePowerButtonState(active: Boolean) {
        val container = popupView as? LinearLayout ?: return
        val powerBtn = container.tag as? ImageButton ?: return
        val appearance = AppSettings.popupSettings.value
        if (active) {
            powerBtn.setColorFilter(appearance.powerEnabledColor)
        } else {
            powerBtn.setColorFilter(appearance.powerDisabledColor)
        }
    }

    // ── Appearance Observer (colors + scale) ─────────────────────────────────

    /**
     * Observes [AppSettings.popupSettings] and applies color changes in-place.
     *
     * Scale changes require a full rebuild because paddings/sizes are baked into
     * the view hierarchy at construction time.
     */
    private fun startObservingAppearance() {
        appearanceObserveJob?.cancel()
        var lastScale = AppSettings.popupSettings.value.scale
        appearanceObserveJob = observeScope.launch {
            AppSettings.popupSettings.collectLatest { appearance ->
                mainHandler.post {
                    if (popupView == null) return@post
                    if (appearance.scale != lastScale) {
                        // Scale changed → rebuild the view in-place
                        lastScale = appearance.scale
                        rebuildView(appearance)
                    } else {
                        // Only colors changed → update in-place (no flicker)
                        applyColorsInPlace(appearance)
                    }
                }
            }
        }
    }

    /** Updates only the color-related properties of the existing view tree. */
    private fun applyColorsInPlace(appearance: PopupAppearanceSettings) {
        val container = popupView as? LinearLayout ?: return

        // Update background GradientDrawable color
        (container.background as? GradientDrawable)?.setColor(appearance.backgroundColor)

        // Walk children by index (matches buildPopupView order)
        // 0: dragHandle, 1: label, 2: divider, 3: powerBtn, 4: divider2, 5: closeBtn
        if (container.childCount < 6) return
        val dragHandle = container.getChildAt(0) as? TextView
        val label = container.getChildAt(1) as? TextView
        val divider = container.getChildAt(2)
        val powerBtn = container.getChildAt(3) as? ImageButton
        val divider2 = container.getChildAt(4)
        val closeBtn = container.getChildAt(5) as? ImageButton

        dragHandle?.setTextColor(blendAlpha(appearance.textColor, 0.8f))
        label?.setTextColor(appearance.textColor)
        divider?.setBackgroundColor(appearance.dividerColor)
        divider2?.setBackgroundColor(appearance.dividerColor)
        closeBtn?.setColorFilter(appearance.closeColor)

        // Power button color depends on current automation state
        val isActive = !ServiceState.isAutomationPaused.value
        powerBtn?.setColorFilter(
            if (isActive) appearance.powerEnabledColor else appearance.powerDisabledColor
        )
    }

    /** Replaces the popup view with a freshly-built one (used when scale changes). */
    private fun rebuildView(appearance: PopupAppearanceSettings) {
        val currentParams = layoutParams ?: return
        val currentView = popupView ?: return

        val newView = buildPopupView(appearance)
        try {
            windowManager.removeView(currentView)
            windowManager.addView(newView, currentParams)
            popupView = newView
            // Re-apply power state color on the new view
            updatePowerButtonState(!ServiceState.isAutomationPaused.value)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    /** Blend the alpha component of an ARGB int color to the specified [alpha] (0f–1f). */
    private fun blendAlpha(color: Int, alpha: Float): Int {
        val a = (0xFF * alpha).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }
}
