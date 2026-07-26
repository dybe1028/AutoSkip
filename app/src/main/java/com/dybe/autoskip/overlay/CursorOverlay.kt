package com.dybe.autoskip.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import com.dybe.autoskip.models.CursorSettings
import com.dybe.autoskip.models.CursorShape
import com.dybe.autoskip.models.CursorVisibility

/**
 * CursorOverlay — hiển thị con trỏ ảo nổi trên màn hình.
 *
 * Tự động scale kích thước theo màn hình thực tế (dp to px),
 * tạo viền tương phản cao để nhìn rõ trên cả nền tối lẫn nền sáng.
 */
class CursorOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var cursorView: CursorView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentSettings = CursorSettings()

    private val hideRunnable = Runnable { hideCursorView() }

    // ─── Public API ───────────────────────────────────────────────────────────

    fun show(settings: CursorSettings = CursorSettings()) {
        currentSettings = settings
        if (settings.visibility == CursorVisibility.ALWAYS) {
            showCursorView()
        } else {
            hideCursorView()
        }
    }

    fun hide() {
        mainHandler.removeCallbacks(hideRunnable)
        hideCursorView()
    }

    fun updateSettings(settings: CursorSettings) {
        currentSettings = settings
        mainHandler.post {
            cursorView?.applySettings(settings)
            if (settings.visibility == CursorVisibility.ALWAYS) {
                showCursorView()
            } else {
                hideCursorView()
            }
        }
    }

    fun moveTo(x: Float, y: Float) {
        mainHandler.post {
            if (cursorView == null) {
                showCursorView()
            }
            val params = layoutParams ?: return@post
            val view = cursorView ?: return@post

            val tipOffset = view.getTipOffsetPx()
            params.x = (x - tipOffset).toInt()
            params.y = (y - tipOffset).toInt()

            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {}

            view.animateMove()
        }
    }

    fun showClick() {
        mainHandler.post {
            if (currentSettings.visibility == CursorVisibility.ADS_ONLY) {
                showCursorView()
                mainHandler.removeCallbacks(hideRunnable)
                mainHandler.postDelayed(hideRunnable, ADS_ONLY_HIDE_DELAY_MS)
            }
            cursorView?.animateClick()
        }
    }

    // ─── Private Helpers ──────────────────────────────────────────────────────

    private fun showCursorView() {
        mainHandler.post {
            if (cursorView != null) {
                cursorView?.applySettings(currentSettings)
                return@post
            }
            val params = buildLayoutParams()
            try {
                val view = CursorView(context, currentSettings)
                windowManager.addView(view, params)
                cursorView = view
                layoutParams = params
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun hideCursorView() {
        mainHandler.post {
            cursorView?.let {
                it.cancelAllAnimations()
                try { windowManager.removeView(it) } catch (_: Exception) {}
                cursorView = null
                layoutParams = null
            }
        }
    }

    private fun buildLayoutParams(): WindowManager.LayoutParams {
        val density = context.resources.displayMetrics.density
        val viewSizePx = (VIEW_SIZE_DP * density).toInt()
        val tipOffsetPx = 36f * density

        val displayMetrics = context.resources.displayMetrics
        val screenCenterX = displayMetrics.widthPixels / 2f
        val screenCenterY = displayMetrics.heightPixels / 2f

        return WindowManager.LayoutParams(
            viewSizePx,
            viewSizePx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenCenterX - tipOffsetPx).toInt()
            y = (screenCenterY - tipOffsetPx).toInt()
        }
    }

    // ─── CursorView ───────────────────────────────────────────────────────────

    private class CursorView(context: Context, settings: CursorSettings) : View(context) {

        private val density = context.resources.displayMetrics.density
        private val tipOffsetPx = 36f * density

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            pathEffect = android.graphics.CornerPathEffect(4f * density)
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * density
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            pathEffect = android.graphics.CornerPathEffect(4f * density)
        }
        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f * density
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(120, 0, 0, 0)
            pathEffect = android.graphics.CornerPathEffect(4f * density)
        }

        private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * density
        }
        private val rippleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private var currentShape = settings.shape
        private var currentScale = settings.scale

        private val arrowPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(26f * density, 10f * density)
            lineTo(15f * density, 15f * density)
            lineTo(10f * density, 26f * density)
            close()
        }

        private var rippleRadius = 0f
        private var rippleAlpha = 0
        private var rippleAnimator: ValueAnimator? = null
        private var cursorScaleAnim = 1f
        private var moveAnimator: ValueAnimator? = null

        init {
            applySettings(settings)
        }

        fun getTipOffsetPx(): Float = tipOffsetPx

        fun applySettings(settings: CursorSettings) {
            currentShape = settings.shape
            currentScale = settings.scale

            fillPaint.color = settings.color
            strokePaint.color = settings.outlineColor

            val accentColor = if (settings.color == Color.BLACK) Color.parseColor("#FF6B35") else settings.color
            ripplePaint.color = accentColor
            rippleFillPaint.color = accentColor

            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val tipX = tipOffsetPx
            val tipY = tipOffsetPx

            // 1. Ripple animation
            if (rippleRadius > 0f) {
                rippleFillPaint.alpha = (rippleAlpha * 0.2f).toInt().coerceIn(0, 255)
                canvas.drawCircle(tipX, tipY, rippleRadius, rippleFillPaint)
                ripplePaint.alpha = rippleAlpha.coerceIn(0, 255)
                canvas.drawCircle(tipX, tipY, rippleRadius, ripplePaint)
            }

            // 2. Shape rendering
            canvas.save()
            canvas.scale(currentScale * cursorScaleAnim, currentScale * cursorScaleAnim, tipX, tipY)
            canvas.translate(tipX, tipY)

            when (currentShape) {
                CursorShape.ARROW -> {
                    canvas.drawPath(arrowPath, shadowPaint)
                    canvas.drawPath(arrowPath, fillPaint)
                    canvas.drawPath(arrowPath, strokePaint)
                }
                CursorShape.CIRCLE -> {
                    val r = 14f * density
                    canvas.drawCircle(0f, 0f, r + 2f, shadowPaint)
                    canvas.drawCircle(0f, 0f, r, fillPaint)
                    canvas.drawCircle(0f, 0f, r, strokePaint)
                }
                CursorShape.CROSSHAIR -> drawCrosshair(canvas)
            }

            canvas.restore()
        }

        private fun drawCrosshair(canvas: Canvas) {
            val arm = 18f * density
            val gap = 5f * density
            // Shadow
            canvas.drawLine(-arm, 0f, -gap, 0f, shadowPaint)
            canvas.drawLine(gap, 0f, arm, 0f, shadowPaint)
            canvas.drawLine(0f, -arm, 0f, -gap, shadowPaint)
            canvas.drawLine(0f, gap, 0f, arm, shadowPaint)
            // Stroke
            canvas.drawLine(-arm, 0f, -gap, 0f, strokePaint)
            canvas.drawLine(gap, 0f, arm, 0f, strokePaint)
            canvas.drawLine(0f, -arm, 0f, -gap, strokePaint)
            canvas.drawLine(0f, gap, 0f, arm, strokePaint)
            // Center dot
            canvas.drawCircle(0f, 0f, 3f * density, fillPaint)
        }

        fun animateMove() {
            moveAnimator?.cancel()
            moveAnimator = ValueAnimator.ofFloat(1f, 0.82f, 1.10f, 1f).apply {
                duration = 220
                interpolator = OvershootInterpolator(3f)
                addUpdateListener {
                    cursorScaleAnim = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun animateClick() {
            rippleAnimator?.cancel()
            rippleRadius = 2f * density
            rippleAlpha = 240

            rippleAnimator = ValueAnimator.ofFloat(2f * density, 55f * density).apply {
                duration = 550
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    rippleRadius = anim.animatedValue as Float
                    rippleAlpha = (240 * (1f - anim.animatedFraction)).toInt().coerceIn(0, 255)
                    invalidate()
                }
                start()
            }
        }

        fun cancelAllAnimations() {
            moveAnimator?.cancel()
            rippleAnimator?.cancel()
        }
    }

    companion object {
        private const val VIEW_SIZE_DP = 96f
        private const val ADS_ONLY_HIDE_DELAY_MS = 5000L
    }
}
