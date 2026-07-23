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

class BorderOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: BorderView? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    fun show(settings: OverlaySettings) {
        mainHandler.post {
            // If already attached, do nothing
            if (overlayView != null) return@post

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
            )

            try {
                windowManager.addView(view, params)
                overlayView = view
            } catch (e: Exception) {
                e.printStackTrace()
            }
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

    private class BorderView(context: Context, private val settings: OverlaySettings) : View(context) {
        private var animator: ValueAnimator? = null
        private var currentAlpha = (settings.opacity * 255).toInt()

        private val paint = Paint().apply {
            color = settings.color
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(settings.thickness.toFloat())
            alpha = currentAlpha
            isAntiAlias = true
        }

        private val rect = RectF()

        init {
            startAnimation()
        }

        private fun startAnimation() {
            if (settings.animationType == AnimationType.PULSE) {
                animator = ValueAnimator.ofInt((settings.opacity * 255).toInt(), (settings.opacity * 100).toInt()).apply {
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
        }

        fun stopAnimation() {
            animator?.cancel()
            animator = null
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val stroke = paint.strokeWidth
            rect.set(stroke / 2, stroke / 2, width.toFloat() - stroke / 2, height.toFloat() - stroke / 2)
            
            val radius = dpToPx(settings.cornerRadius.toFloat())
            canvas.drawRoundRect(rect, radius, radius, paint)
        }

        private fun dpToPx(dp: Float): Float {
            return dp * context.resources.displayMetrics.density
        }
    }
}