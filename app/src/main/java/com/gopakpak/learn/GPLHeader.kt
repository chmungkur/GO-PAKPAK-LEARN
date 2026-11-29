package com.gopakpak.learn

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

object GPLHeader {

    fun create(
        activity: Activity,
        title: String,
        darkMode: Boolean = GPLTheme.isDark(activity),
        fontScale: Float = GPLTypography.scale(activity),
        onBack: () -> Unit = { activity.finish() },
        onTitleCreated: (TextView) -> Unit = {},
        showCoinBalance: Boolean = false,
        onCoinClick: () -> Unit = {},
        onCoinViewCreated: (TextView) -> Unit = {}
    ): LinearLayout {

        val palette = GPLTheme.colors(activity)

        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(activity, 14), dp(activity, 8), dp(activity, 14), dp(activity, 8))
            setBackgroundColor(palette.navy)
            minimumHeight = dp(activity, 64)
        }

        val back = TextView(activity).apply {
            text = "‹"
            textSize = 32f * fontScale
            setTextColor(palette.gold)
            gravity = Gravity.CENTER
            setPadding(0, 0, dp(activity, 12), 0)
            isClickable = true
            isFocusable = true
            contentDescription = "Kembali"
            setOnClickListener { onBack() }
        }

        header.addView(
            back,
            LinearLayout.LayoutParams(dp(activity, 42), dp(activity, 48))
        )

        val headerTitle = TextView(activity).apply {
            text = TextFormat.titleCase(title)
            textSize = 20f * fontScale
            setTextColor(if (darkMode) palette.textPrimary else Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 2
        }

        onTitleCreated(headerTitle)

        header.addView(
            headerTitle,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        if (showCoinBalance) {
            val coinView = TextView(activity).apply {
                text = "🪙${GPLCoinManager.getBalance(activity)}"
                textSize = 12f * fontScale
                setTextColor(palette.gold)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(activity, 9), dp(activity, 7), dp(activity, 9), dp(activity, 7))
                background = GradientDrawable().apply {
                    cornerRadius = dp(activity, 18).toFloat()
                    setColor(
                        if (darkMode) Color.rgb(35, 43, 57)
                        else Color.rgb(255, 250, 235)
                    )
                    setStroke(dp(activity, 1), palette.gold)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Saldo koin. Ketuk untuk melihat riwayat."
                setOnClickListener { onCoinClick() }
            }

            onCoinViewCreated(coinView)

            header.addView(
                coinView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        return header
    }

    private fun dp(activity: Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density + 0.5f).toInt()
}