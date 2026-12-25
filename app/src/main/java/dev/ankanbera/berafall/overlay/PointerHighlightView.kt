package dev.ankanbera.berafall.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import dev.ankanbera.berafall.core.model.ScreenBounds
import kotlin.math.max

/**
 * Full-screen FLAG_NOT_TOUCHABLE overlay drawing:
 * 1) Glowing Sky Blue cursor arrow smoothly animated to target (x, y)
 * 2) Pulsing circular/rounded-pill highlight ring for "দেখিয়ে দাও" requests with label chip
 */
class PointerHighlightView(context: Context) : View(context) {

    private var state = PointerHighlightState()
    private var currentX = 0f
    private var currentY = 0f
    private var pulsePhase = 0f

    private var moveAnimator: ValueAnimator? = null
    private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1400L
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener {
            pulsePhase = it.animatedValue as Float
            if (state.visible) invalidate()
        }
    }

    private val skyBlue = Color.parseColor("#2196F3")
    private val skyBlueDeep = Color.parseColor("#0061A4")

    private val ringFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(36, 33, 150, 243)
    }

    private val ringStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3.5f)
        color = skyBlue
    }

    private val outerHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(8f)
        color = Color.argb(75, 33, 150, 243)
    }

    private val chipBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = skyBlueDeep
    }

    private val chipTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = sp(13f)
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    private val pointerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(85, 33, 150, 243)
    }

    private val pointerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = skyBlue
    }

    private val pointerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2.2f)
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }

    private val pointerPath = Path()
    private val tempRect = RectF()

    fun applyState(newState: PointerHighlightState) {
        val wasVisible = state.visible
        state = newState

        if (!newState.visible) {
            moveAnimator?.cancel()
            if (pulseAnimator.isRunning) pulseAnimator.cancel()
            visibility = GONE
            invalidate()
            return
        }

        visibility = VISIBLE
        if (!wasVisible) {
            currentX = newState.pointerX
            currentY = newState.pointerY
        } else {
            animatePointerTo(newState.pointerX, newState.pointerY)
        }
        if (!pulseAnimator.isRunning) pulseAnimator.start()
        invalidate()
    }

    private fun animatePointerTo(targetX: Float, targetY: Float) {
        val startX = currentX
        val startY = currentY
        moveAnimator?.cancel()
        moveAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                currentX = startX + (targetX - startX) * f
                currentY = startY + (targetY - startY) * f
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!state.visible) return

        state.highlightBounds?.let { drawHighlight(canvas, it, state.highlightLabel) }
        drawPointer(canvas, currentX, currentY)
    }

    private fun drawHighlight(canvas: Canvas, b: ScreenBounds, label: String?) {
        val pad = dp(8f) + dp(8f) * pulsePhase
        val cx = b.centerX.toFloat()
        val cy = b.centerY.toFloat()
        val width = (b.right - b.left).toFloat()
        val height = (b.bottom - b.top).toFloat()

        // Use a crisp circular ring for compact icons/buttons, rounded capsule for wide fields.
        val isCompact = max(width, height) <= dp(120f)
        outerHaloPaint.alpha = (95 - 55 * pulsePhase).toInt().coerceIn(25, 110)

        if (isCompact) {
            val baseRadius = max(width, height) / 2f + dp(10f)
            val radius = baseRadius + dp(8f) * pulsePhase
            canvas.drawCircle(cx, cy, baseRadius, ringFillPaint)
            canvas.drawCircle(cx, cy, radius, outerHaloPaint)
            canvas.drawCircle(cx, cy, baseRadius, ringStrokePaint)
        } else {
            tempRect.set(b.left - pad, b.top - pad, b.right + pad, b.bottom + pad)
            val corner = dp(20f)
            canvas.drawRoundRect(tempRect, corner, corner, outerHaloPaint)
            tempRect.set(b.left - dp(6f), b.top - dp(6f), b.right + dp(6f), b.bottom + dp(6f))
            canvas.drawRoundRect(tempRect, corner, corner, ringFillPaint)
            canvas.drawRoundRect(tempRect, corner, corner, ringStrokePaint)
        }

        if (!label.isNullOrBlank()) {
            val textW = chipTextPaint.measureText(label)
            val chipW = textW + dp(22f)
            val chipH = dp(28f)
            val chipTop = (b.top - chipH - dp(16f)).coerceAtLeast(dp(48f))
            val maxLeft = (this.width - chipW - dp(12f)).coerceAtLeast(dp(12f))
            val chipLeft = (cx - chipW / 2f).coerceIn(dp(12f), maxLeft)
            tempRect.set(chipLeft, chipTop, chipLeft + chipW, chipTop + chipH)
            canvas.drawRoundRect(tempRect, chipH / 2f, chipH / 2f, chipBgPaint)
            val baseline = chipTop + chipH / 2f - (chipTextPaint.descent() + chipTextPaint.ascent()) / 2f
            canvas.drawText(label, tempRect.centerX(), baseline, chipTextPaint)
        }
    }

    private fun drawPointer(canvas: Canvas, x: Float, y: Float) {
        val glowR = dp(18f) + dp(5f) * pulsePhase
        pointerGlowPaint.alpha = (95 - 35 * pulsePhase).toInt().coerceIn(30, 110)
        canvas.drawCircle(x + dp(2f), y + dp(2f), glowR, pointerGlowPaint)

        val scale = dp(1.1f)
        pointerPath.reset()
        pointerPath.moveTo(x, y)
        pointerPath.lineTo(x + 18f * scale, y + 9.5f * scale)
        pointerPath.lineTo(x + 9.5f * scale, y + 12.2f * scale)
        pointerPath.lineTo(x + 6.8f * scale, y + 20.5f * scale)
        pointerPath.close()

        canvas.drawPath(pointerPath, pointerFillPaint)
        canvas.drawPath(pointerPath, pointerStrokePaint)
    }

    override fun onDetachedFromWindow() {
        moveAnimator?.cancel()
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
}
