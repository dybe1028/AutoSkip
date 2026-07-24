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

/**
 * CursorOverlay — hiển thị một con trỏ chuột ảo trên màn hình.
 *
 * Dùng để debug vị trí app đang click/tap.
 *   - [show]       : thêm con trỏ lên màn hình
 *   - [hide]       : xoá con trỏ khỏi màn hình
 *   - [moveTo]     : di chuyển con trỏ tới toạ độ (x, y) với animation nhẹ
 *   - [showClick]  : phát hiệu ứng ripple cam tại đầu mũi tên (biểu thị đã tap)
 */
class CursorOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var cursorView: CursorView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    // ─── Public API ───────────────────────────────────────────────────────────

    /** Hiển thị con trỏ ảo */
    fun show() {
        mainHandler.post {
            if (cursorView != null) return@post

            val params = buildLayoutParams()
            try {
                val view = CursorView(context)
                windowManager.addView(view, params)
                cursorView = view
                layoutParams = params
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** Ẩn và xoá con trỏ ảo */
    fun hide() {
        mainHandler.post {
            cursorView?.let {
                it.cancelAllAnimations()
                try { windowManager.removeView(it) } catch (_: Exception) {}
                cursorView = null
                layoutParams = null
            }
        }
    }

    /**
     * Di chuyển đầu mũi tên của con trỏ tới toạ độ màn hình (x, y).
     * Di chuyển mượt mà với animation.
     */
    fun moveTo(x: Float, y: Float) {
        mainHandler.post {
            val params = layoutParams ?: return@post
            val view = cursorView ?: return@post

            // Đặt góc trên-trái của view sao cho TIP (đầu mũi) nằm đúng tại (x, y)
            params.x = (x - TIP_OFFSET_X).toInt()
            params.y = (y - TIP_OFFSET_Y).toInt()

            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {}

            view.animateMove()
        }
    }

    /**
     * Phát hiệu ứng ripple tại vị trí hiện tại (biểu thị đã tap).
     */
    fun showClick() {
        mainHandler.post {
            cursorView?.animateClick()
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun buildLayoutParams() = WindowManager.LayoutParams(
        VIEW_SIZE_PX,
        VIEW_SIZE_PX,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 0
        y = 0
    }

    // ─── CursorView ───────────────────────────────────────────────────────────

    private class CursorView(context: Context) : View(context) {

        /* ---- Arrow paints ---- */
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
            pathEffect = android.graphics.CornerPathEffect(8f) // Bo tròn mượt các góc giống hệt thiết kế
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            pathEffect = android.graphics.CornerPathEffect(8f)
        }

        /* ---- Ripple paint ---- */
        private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF6B35")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val rippleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#44FF6B35")
            style = Paint.Style.FILL
        }

        /* ---- Rounded Arrow Path (Matching the user image) ---- */
        private val arrowPath = Path().apply {
            moveTo(0f, 0f)          // Đỉnh mũi con trỏ
            lineTo(55f, 22f)         // Cạnh trên xòe sang phải
            lineTo(32f, 32f)         // Góc lõm ở giữa
            lineTo(22f, 55f)         // Cạnh dưới xòe xuống
            close()
        }

        /* ---- Animation state ---- */
        private var rippleRadius = 0f
        private var rippleAlpha = 0
        private var rippleAnimator: ValueAnimator? = null

        private var cursorScale = 1f
        private var moveAnimator: ValueAnimator? = null

        // ── Draw ──────────────────────────────────────────────────────────────

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val tipX = TIP_OFFSET_X
            val tipY = TIP_OFFSET_Y

            // 1. Ripple behind cursor
            if (rippleRadius > 0f) {
                rippleFillPaint.alpha = (rippleAlpha * 0.15f).toInt()
                canvas.drawCircle(tipX, tipY, rippleRadius, rippleFillPaint)
                ripplePaint.alpha = rippleAlpha
                canvas.drawCircle(tipX, tipY, rippleRadius, ripplePaint)
            }

            // 2. Arrow (scale pivot = tip)
            canvas.save()
            canvas.scale(cursorScale, cursorScale, tipX, tipY)
            canvas.translate(tipX, tipY)
            canvas.drawPath(arrowPath, fillPaint)
            canvas.drawPath(arrowPath, strokePaint)
            canvas.restore()
        }

        // ── Animations ────────────────────────────────────────────────────────

        fun animateMove() {
            moveAnimator?.cancel()
            moveAnimator = ValueAnimator.ofFloat(1f, 0.80f, 1.08f, 1f).apply {
                duration = 220
                interpolator = OvershootInterpolator(3f)
                addUpdateListener {
                    cursorScale = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun animateClick() {
            rippleAnimator?.cancel()
            rippleRadius = 2f
            rippleAlpha = 230

            rippleAnimator = ValueAnimator.ofFloat(2f, 90f).apply {
                duration = 600
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    rippleRadius = anim.animatedValue as Float
                    rippleAlpha = (230 * (1f - anim.animatedFraction)).toInt()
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
        /** Kích thước view chứa con trỏ (pixel) — đủ lớn để chứa arrow + ripple */
        private const val VIEW_SIZE_PX = 220

        /**
         * Vị trí của đầu mũi tên trong toạ độ nội bộ của view.
         * Khi đặt window tại (params.x, params.y), đầu mũi sẽ khớp với toạ độ màn hình mong muốn.
         */
        private const val TIP_OFFSET_X = 80f
        private const val TIP_OFFSET_Y = 80f
    }
}
