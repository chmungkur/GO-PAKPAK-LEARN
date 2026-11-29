package com.gopakpak.learn

import android.content.Context

object GPLTypography {

    fun scale(context: Context): Float {
        return when (
            GPLStore.settings(context).getInt("font_size", 1).coerceIn(0, 2)
        ) {
            0 -> 0.90f
            2 -> 1.20f
            else -> 1.00f
        }
    }

    fun textSize(context: Context, baseSize: Float): Float {
        return baseSize * scale(context)
    }
}
