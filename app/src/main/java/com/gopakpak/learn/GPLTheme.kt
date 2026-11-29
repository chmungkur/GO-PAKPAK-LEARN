package com.gopakpak.learn

import android.content.Context
import android.graphics.Color

object GPLTheme {

    data class Palette(
        val isDark: Boolean,
        val background: Int,
        val surface: Int,
        val surfaceAlt: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val border: Int,
        val navy: Int,
        val gold: Int,
        val success: Int,
        val error: Int
    )

    fun isDark(context: Context): Boolean = false

    fun colors(context: Context): Palette {
        return Palette(
            isDark = false,
            background = Color.rgb(248, 246, 237),
            surface = Color.WHITE,
            surfaceAlt = Color.rgb(245, 241, 232),
            textPrimary = Color.rgb(29, 42, 62),
            textSecondary = Color.rgb(102, 112, 133),
            border = Color.rgb(232, 224, 204),
            navy = Color.rgb(10, 27, 61),
            gold = Color.rgb(205, 164, 76),
            success = Color.rgb(57, 115, 77),
            error = Color.rgb(190, 55, 55)
        )
    }
}
