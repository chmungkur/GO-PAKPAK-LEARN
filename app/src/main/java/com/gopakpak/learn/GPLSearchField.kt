package com.gopakpak.learn

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.text.TextWatcher
import android.text.Editable

class GPLSearchField @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : EditText(context, attrs, defStyleAttr) {

    private val palette = GPLTheme.colors(context)

    private var labelText = hint?.toString().orEmpty()
    private var floatingProgress = 0f
    private var activeColor = palette.gold
    private var normalBorderColor = palette.border
    private var fillColor = palette.surface
    private var labelColor = palette.textSecondary

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(10f)
        typeface = typeface
        color = labelColor
    }

    private val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }

    private var labelAnimator: ValueAnimator? = null
    private var searchBackgroundEnabled = true
    private var pendingSearch: Runnable? = null

    init {
        setSingleLine(true)
        gravity = Gravity.CENTER_VERTICAL
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textSecondary)
        setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(context, 14f)
        )

        minHeight = dp(48)
        setPadding(dp(14), dp(8), dp(14), dp(8))

        background = makeBackground(normalBorderColor)

        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                updateFloatingState()
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })

        updateFloatingState(false)
    }

    fun setSearchLabel(value: String) {
        labelText = value
        hint = if (hasFocus() || !text.isNullOrEmpty()) "" else labelText
        invalidate()
    }

    fun setSearchColors(
        fill: Int,
        border: Int,
        active: Int,
        text: Int,
        secondary: Int
    ) {
        fillColor = fill
        normalBorderColor = border
        activeColor = active
        labelColor = secondary

        setTextColor(text)
        setHintTextColor(secondary)

        labelPaint.color = secondary
        coverPaint.color = fill

        background = if (searchBackgroundEnabled) {
            makeBackground(if (hasFocus()) activeColor else normalBorderColor)
        } else {
            null
        }
        invalidate()
    }

    fun setSearchBackgroundEnabled(enabled: Boolean) {
        searchBackgroundEnabled = enabled
        background = if (enabled) {
            makeBackground(if (hasFocus()) activeColor else normalBorderColor)
        } else {
            null
        }
        invalidate()
    }

    fun setOnDebouncedQueryListener(
        delayMillis: Long = 160L,
        listener: (String) -> Unit
    ) {
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                pendingSearch?.let { removeCallbacks(it) }

                val query = s?.toString()?.trim().orEmpty()
                val task = Runnable {
                    pendingSearch = null
                    listener(query)
                }

                pendingSearch = task
                postDelayed(task, delayMillis)
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun updateFloatingState(animate: Boolean = true) {
        val shouldFloat = hasFocus() || !text.isNullOrEmpty()
        val target = if (shouldFloat) 1f else 0f

        labelAnimator?.cancel()

        if (animate && floatingProgress != target) {
            labelAnimator = ValueAnimator.ofFloat(floatingProgress, target).apply {
                duration = 160L
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    floatingProgress = it.animatedValue as Float
                    updateContentPadding()
                    invalidate()
                }
                start()
            }
        } else {
            floatingProgress = target
            updateContentPadding()
            invalidate()
        }

        hint = if (shouldFloat) "" else labelText

        background = if (searchBackgroundEnabled) {
            makeBackground(if (hasFocus()) activeColor else normalBorderColor)
        } else {
            null
        }
    }

    private fun updateContentPadding() {
        val top = if (floatingProgress > 0.01f) dp(18) else dp(8)
        setPadding(dp(14), top, dp(14), dp(6))
    }

    override fun onFocusChanged(
        focused: Boolean,
        direction: Int,
        previouslyFocusedRect: android.graphics.Rect?
    ) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        updateFloatingState()
    }

    override fun onDetachedFromWindow() {
        pendingSearch?.let { removeCallbacks(it) }
        pendingSearch = null
        labelAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (floatingProgress <= 0f || labelText.isBlank()) return

        val save = canvas.save()

        val labelSize = sp(10f)
        labelPaint.textSize = labelSize
        labelPaint.color = labelColor

        val x = dp(14).toFloat()
        val baseline = dp(9).toFloat()
        val width = labelPaint.measureText(labelText)

        coverPaint.color = fillColor
        canvas.drawRect(
            x - dp(4),
            0f,
            x + width + dp(4),
            dp(3).toFloat(),
            coverPaint
        )

        canvas.drawText(
            labelText,
            x,
            baseline,
            labelPaint
        )

        canvas.restoreToCount(save)
    }

    private fun makeBackground(stroke: Int) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(fillColor)
            setStroke(dp(1), stroke)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun sp(value: Float): Float =
        value * resources.displayMetrics.scaledDensity
}
