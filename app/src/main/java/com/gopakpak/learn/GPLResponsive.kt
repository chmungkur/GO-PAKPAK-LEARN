package com.gopakpak.learn

import android.content.Context
import android.view.View

/**
 * Sistem ukuran responsif global GO PAKPAK LEARN.
 *
 * Mengukur ruang aktual yang tersedia pada View,
 * bukan mengasumsikan ukuran berdasarkan jenis perangkat.
 */
object GPLResponsive {

    enum class SizeClass {
        COMPACT,
        MEDIUM,
        EXPANDED
    }

    data class WindowSize(
        val widthDp: Float,
        val heightDp: Float,
        val widthClass: SizeClass,
        val heightClass: SizeClass
    )

    /**
     * Konversi dp ke pixel.
     */
    fun dp(context: Context, value: Int): Int {
        val density = context.resources.displayMetrics.density
        return (value * density + 0.5f).toInt()
    }

    fun dp(context: Context, value: Float): Float {
        return value * context.resources.displayMetrics.density
    }

    /**
     * Lebar konten aktual setelah dikurangi padding View.
     */
    fun availableWidthDp(view: View): Float {
        val density = view.resources.displayMetrics.density
        if (density <= 0f || view.width <= 0) return 0f

        val availableWidth = (
            view.width - view.paddingLeft - view.paddingRight
        ).coerceAtLeast(0)

        return availableWidth / density
    }

    /**
     * Tinggi konten aktual setelah dikurangi padding View.
     */
    fun availableHeightDp(view: View): Float {
        val density = view.resources.displayMetrics.density
        if (density <= 0f || view.height <= 0) return 0f

        val availableHeight = (
            view.height - view.paddingTop - view.paddingBottom
        ).coerceAtLeast(0)

        return availableHeight / density
    }

    /**
     * Klasifikasi berdasarkan lebar ruang aktual.
     */
    fun widthClass(widthDp: Float): SizeClass {
        return when {
            widthDp < 600f -> SizeClass.COMPACT
            widthDp < 840f -> SizeClass.MEDIUM
            else -> SizeClass.EXPANDED
        }
    }

    /**
     * Klasifikasi berdasarkan tinggi ruang aktual.
     */
    fun heightClass(heightDp: Float): SizeClass {
        return when {
            heightDp < 480f -> SizeClass.COMPACT
            heightDp < 700f -> SizeClass.MEDIUM
            else -> SizeClass.EXPANDED
        }
    }

    /**
     * Membaca ukuran dan kategori ruang aktual sebuah View.
     */
    fun windowSize(view: View): WindowSize {
        val width = availableWidthDp(view)
        val height = availableHeightDp(view)

        return WindowSize(
            widthDp = width,
            heightDp = height,
            widthClass = widthClass(width),
            heightClass = heightClass(height)
        )
    }

    /**
     * Mengamati perubahan ukuran View.
     *
     * Listener dapat dilepas kembali menggunakan
     * view.removeOnLayoutChangeListener(listener).
     */
    fun observeSizeChanges(
        view: View,
        onSizeChanged: (WindowSize) -> Unit
    ): View.OnLayoutChangeListener {

        val listener = View.OnLayoutChangeListener {
                changedView,
                left,
                top,
                right,
                bottom,
                oldLeft,
                oldTop,
                oldRight,
                oldBottom ->

            val widthChanged = right - left != oldRight - oldLeft
            val heightChanged = bottom - top != oldBottom - oldTop

            if (widthChanged || heightChanged) {
                onSizeChanged(windowSize(changedView))
            }
        }

        view.addOnLayoutChangeListener(listener)
        return listener
    }
}
