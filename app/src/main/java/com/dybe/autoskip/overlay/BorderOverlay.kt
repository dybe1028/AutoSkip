package com.dybe.autoskip.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import com.dybe.autoskip.models.AnimationType
import com.dybe.autoskip.models.OverlaySettings

/**
 * BorderOverlay — Hiển thị viền màn hình tín hiệu đang hoạt động.
 *
 * Tính toán safe insets (tránh status bar, notch, bottom nav bar)
 * để viền luôn hiển thị rõ ràng trên màn hình thực tế.
 */
class BorderOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: BorderView? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun show(settings: OverlaySettings) {
        mainHandler.post {
            if (overlayView != null) {
                overlayView?.updateSettings(settings)
                return@post
            }

            val view = BorderView(context, settings)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            try {
                windowManager.addView(view, params)
                overlayView = view
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateSettings(settings: OverlaySettings) {
        mainHandler.post {
            overlayView?.updateSettings(settings)
        }
    }

    fun hide() {
        mainHandler.post {
            overlayView?.let {
                it.stopAnimation()
                try {
                    windowManager.removeView(it)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                overlayView = null
            }
        }
    }

    private class BorderView(context: Context, private var settings: OverlaySettings) : View(context) {
        private var animator: ValueAnimator? = null
        private var currentAlpha = (settings.opacity * 255).toInt().coerceIn(0, 255)

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.color
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(settings.thickness.toFloat())
            alpha = currentAlpha
        }

        private val rect = RectF()

        init {
            startAnimation()
        }

        fun updateSettings(newSettings: OverlaySettings) {
            this.settings = newSettings
            paint.color = newSettings.color
            paint.strokeWidth = dpToPx(newSettings.thickness.toFloat())
            currentAlpha = (newSettings.opacity * 255).toInt().coerceIn(0, 255)
            paint.alpha = currentAlpha
            startAnimation()
            invalidate()
        }

        private fun startAnimation() {
            stopAnimation()
            val maxAlpha = (settings.opacity * 255).toInt().coerceIn(0, 255)
            val minAlpha = (settings.opacity * 80).toInt().coerceIn(0, 255)

            when (settings.animationType) {
                AnimationType.PULSE -> {
                    animator = ValueAnimator.ofInt(maxAlpha, minAlpha).apply {
                        duration = settings.animationSpeed.toLong()
                        repeatMode = ValueAnimator.REVERSE
                        repeatCount = ValueAnimator.INFINITE
                        interpolator = AccelerateDecelerateInterpolator()
                        addUpdateListener {
                            currentAlpha = it.animatedValue as Int
                            paint.alpha = currentAlpha
                            invalidate()
                        }
                        start()
                    }
                }
                AnimationType.BREATHING -> {
                    animator = ValueAnimator.ofInt(maxAlpha, (settings.opacity * 40).toInt().coerceIn(0, 255)).apply {
                        duration = (settings.animationSpeed * 1.5).toLong()
                        repeatMode = ValueAnimator.REVERSE
                        repeatCount = ValueAnimator.INFINITE
                        interpolator = AccelerateDecelerateInterpolator()
                        addUpdateListener {
                            currentAlpha = it.animatedValue as Int
                            paint.alpha = currentAlpha
                            invalidate()
                        }
                        start()
                    }
                }
                AnimationType.NONE -> {
                    paint.alpha = maxAlpha
                    invalidate()
                }
            }
        }

        fun stopAnimation() {
            animator?.cancel()
            animator = null
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val stroke = paint.strokeWidth
            val halfStroke = stroke / 2f
            
            // Get the absolute physical screen dimensions
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val displayMetrics = android.util.DisplayMetrics()
            windowManager.defaultDisplay.getRealMetrics(displayMetrics)
            val realWidth = displayMetrics.widthPixels.toFloat()
            val realHeight = displayMetrics.heightPixels.toFloat()

            // Match physical screen boundaries exactly with zero insets/margins
            rect.set(
                halfStroke,
                halfStroke,
                realWidth - halfStroke,
                realHeight - halfStroke
            )

            val radius = dpToPx(settings.cornerRadius.toFloat())
            canvas.drawRoundRect(rect, radius, radius, paint)
        }

        private fun dpToPx(dp: Float): Float {
            return dp * context.resources.displayMetrics.density
        }
    }
}