package dev.ankanbera.berafall.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.ankanbera.berafall.R
import kotlin.math.abs

/**
 * Draggable BeraFall Sky floating bubble & status card rendered inside TYPE_ACCESSIBILITY_OVERLAY.
 * Supports: Idle pill, Listening ("Listening..."), Working ("WhatsApp খুলছি...") + Stop,
 * WaitingConfirm (Confirm / Cancel), and Safety Handover ("ভাই, এটা তুমি নিজে করো, আমি করবো না।").
 */
@SuppressLint("ViewConstructor")
class BubbleOverlayView(
    context: Context,
    private val onDragBy: (dx: Int, dy: Int) -> Unit,
    private val onDragEnd: () -> Unit,
    private val onBubbleTap: () -> Unit,
    private val onStopClick: () -> Unit,
    private val onConfirmClick: () -> Unit,
    private val onCancelConfirmClick: () -> Unit,
    private val onDismissHandoverClick: () -> Unit
) : LinearLayout(context) {

    private val skyBlue = Color.parseColor("#2196F3")
    private val skyBlueDeep = Color.parseColor("#0061A4")
    private val skyBlueTint = Color.parseColor("#EAF1FF")
    private val surfaceWhite = Color.parseColor("#FFFFFF")
    private val inkDark = Color.parseColor("#181C22")
    private val inkMuted = Color.parseColor("#404752")
    private val errorRed = Color.parseColor("#BA1A1A")
    private val amberDeep = Color.parseColor("#904D00")
    private val amberTint = Color.parseColor("#FFF4E5")

    private val headerRow = LinearLayout(context)
    private val iconView = ImageView(context)
    private val titleView = TextView(context)
    private val subtitleView = TextView(context)
    private val stopButton = makePillButton("থামাও", errorRed, Color.WHITE)
    private val actionsRow = LinearLayout(context)
    private val confirmButton = makePillButton("নিশ্চিত করো", skyBlueDeep, Color.WHITE)
    private val cancelButton = makePillButton("বাতিল", skyBlueTint, skyBlueDeep)
    private val handoverOkButton = makePillButton("ঠিক আছে", amberDeep, Color.WHITE)

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false
    private val touchSlopPx = dp(8).toFloat()

    init {
        orientation = VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        elevation = dp(10).toFloat()
        background = roundedBg(surfaceWhite, strokeColor = Color.parseColor("#DBE3F0"), radiusDp = 22)

        // Header row: Logo/Mic + Status text + emergency Stop pill
        headerRow.orientation = HORIZONTAL
        headerRow.gravity = Gravity.CENTER_VERTICAL

        iconView.setImageResource(R.drawable.ic_berafall_logo)
        val iconLp = LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(10) }
        headerRow.addView(iconView, iconLp)

        val textCol = LinearLayout(context).apply { orientation = VERTICAL }
        titleView.apply {
            setTextColor(inkDark)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            text = "BeraFall"
            maxLines = 2
        }
        subtitleView.apply {
            setTextColor(inkMuted)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 3
            visibility = View.GONE
        }
        textCol.addView(titleView)
        textCol.addView(subtitleView)
        headerRow.addView(textCol, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8)
        })

        stopButton.setOnClickListener { onStopClick() }
        stopButton.visibility = View.GONE
        headerRow.addView(stopButton)
        addView(headerRow, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        // Action buttons row (Confirm / Cancel / Handover OK)
        actionsRow.orientation = HORIZONTAL
        actionsRow.gravity = Gravity.END
        actionsRow.visibility = View.GONE
        val actionRowLp = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        }
        confirmButton.setOnClickListener { onConfirmClick() }
        cancelButton.setOnClickListener { onCancelConfirmClick() }
        handoverOkButton.setOnClickListener { onDismissHandoverClick() }

        actionsRow.addView(cancelButton, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(8)
        })
        actionsRow.addView(confirmButton)
        actionsRow.addView(handoverOkButton)
        addView(actionsRow, actionRowLp)

        // Allow dragging from the whole bubble card while still letting buttons receive clicks.
        setOnTouchListener { _, event -> handleDragTouch(event) }
        headerRow.setOnTouchListener { _, event -> handleDragTouch(event) }
    }

    fun render(state: FloatingBubbleState) {
        when (state) {
            FloatingBubbleState.Hidden -> {
                visibility = View.GONE
            }
            FloatingBubbleState.Idle -> {
                visibility = View.VISIBLE
                background = roundedBg(surfaceWhite, Color.parseColor("#DBE3F0"), 28)
                iconView.setImageResource(R.drawable.ic_berafall_logo)
                titleView.text = "BeraFall"
                titleView.setTextColor(inkDark)
                subtitleView.visibility = View.GONE
                stopButton.visibility = View.GONE
                actionsRow.visibility = View.GONE
            }
            FloatingBubbleState.Listening -> {
                visibility = View.VISIBLE
                background = roundedBg(skyBlueTint, skyBlue, 22)
                iconView.setImageResource(android.R.drawable.ic_btn_speak_now)
                iconView.setColorFilter(skyBlueDeep)
                titleView.text = "Listening..."
                titleView.setTextColor(skyBlueDeep)
                subtitleView.text = "বলুন, কী করতে হবে?"
                subtitleView.setTextColor(inkMuted)
                subtitleView.visibility = View.VISIBLE
                stopButton.visibility = View.VISIBLE
                actionsRow.visibility = View.GONE
            }
            is FloatingBubbleState.Working -> {
                visibility = View.VISIBLE
                background = roundedBg(surfaceWhite, skyBlue, 22)
                iconView.setImageResource(R.drawable.ic_berafall_logo)
                iconView.clearColorFilter()
                titleView.text = state.statusText
                titleView.setTextColor(inkDark)
                subtitleView.text = "কাজ চলছে… থামাতে ‘থামাও’ চাপুন"
                subtitleView.setTextColor(inkMuted)
                subtitleView.visibility = View.VISIBLE
                stopButton.visibility = View.VISIBLE
                actionsRow.visibility = View.GONE
            }
            is FloatingBubbleState.WaitingConfirm -> {
                visibility = View.VISIBLE
                background = roundedBg(skyBlueTint, skyBlueDeep, 22)
                iconView.setImageResource(R.drawable.ic_berafall_logo)
                iconView.clearColorFilter()
                titleView.text = "নিশ্চিত করবেন?"
                titleView.setTextColor(skyBlueDeep)
                subtitleView.text = state.request.summary
                subtitleView.setTextColor(inkDark)
                subtitleView.visibility = View.VISIBLE
                stopButton.visibility = View.GONE
                actionsRow.visibility = View.VISIBLE
                confirmButton.visibility = View.VISIBLE
                cancelButton.visibility = View.VISIBLE
                handoverOkButton.visibility = View.GONE
            }
            is FloatingBubbleState.Handover -> {
                visibility = View.VISIBLE
                background = roundedBg(amberTint, amberDeep, 22)
                iconView.setImageResource(android.R.drawable.ic_dialog_alert)
                iconView.setColorFilter(amberDeep)
                titleView.text = state.message
                titleView.setTextColor(amberDeep)
                subtitleView.text = "Password / OTP / CAPTCHA / UPI সুরক্ষায় থামানো হয়েছে"
                subtitleView.setTextColor(inkDark)
                subtitleView.visibility = View.VISIBLE
                stopButton.visibility = View.GONE
                actionsRow.visibility = View.VISIBLE
                confirmButton.visibility = View.GONE
                cancelButton.visibility = View.GONE
                handoverOkButton.visibility = View.VISIBLE
            }
        }
        if (state !is FloatingBubbleState.Listening && state !is FloatingBubbleState.Handover) {
            iconView.clearColorFilter()
        }
    }

    private fun handleDragTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (!isDragging && (abs(totalDx) > touchSlopPx || abs(totalDy) > touchSlopPx)) {
                    isDragging = true
                }
                if (isDragging) {
                    val stepX = (event.rawX - lastRawX).toInt()
                    val stepY = (event.rawY - lastRawY).toInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    if (stepX != 0 || stepY != 0) onDragBy(stepX, stepY)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDragging) {
                    onDragEnd()
                } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                    onBubbleTap()
                }
                isDragging = false
                return true
            }
        }
        return false
    }

    private fun makePillButton(label: String, bgColor: Int, textColor: Int): Button =
        Button(context).apply {
            text = label
            isAllCaps = false
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(34)
            minimumHeight = dp(34)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(12), dp(4), dp(12), dp(4))
            background = roundedBg(bgColor, null, 18)
        }

    private fun roundedBg(fillColor: Int, strokeColor: Int?, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fillColor)
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}
