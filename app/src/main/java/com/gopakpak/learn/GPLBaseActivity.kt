package com.gopakpak.learn

import androidx.fragment.app.FragmentActivity
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

abstract class GPLBaseActivity : FragmentActivity() {

    private var appliedFontScale: Float? = null
    private var globalInsetsInstalled = false

    private var responsiveObservedView: View? = null
    private var responsiveSizeListener: View.OnLayoutChangeListener? = null

    private var currentResponsiveSize = GPLResponsive.WindowSize(
        0f, 0f,
        GPLResponsive.SizeClass.COMPACT,
        GPLResponsive.SizeClass.COMPACT
    )

    protected val responsiveSize: GPLResponsive.WindowSize
        get() = currentResponsiveSize

    protected val contentWidthDp: Float
        get() = currentResponsiveSize.widthDp

    protected val contentHeightDp: Float
        get() = currentResponsiveSize.heightDp

    protected open fun onResponsiveSizeChanged(
        size: GPLResponsive.WindowSize
    ) {}

    protected val globalColors: GPLTheme.Palette
        get() = GPLTheme.colors(this)

    protected val globalFontScale: Float
        get() = GPLTypography.scale(this)

    protected open fun useNavyNavigationBar(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme)
        appliedFontScale = GPLTypography.scale(this)

        super.onCreate(savedInstanceState)

        applyGlobalSystemBars()
        installGlobalWindowInsets()
    }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        requestGlobalInsets()
    }

    override fun setContentView(view: View) {
        super.setContentView(view)
        requestGlobalInsets()
    }

    override fun setContentView(
        view: View,
        params: ViewGroup.LayoutParams
    ) {
        super.setContentView(view, params)
        requestGlobalInsets()
    }

    override fun onResume() {
        super.onResume()

        val currentFontScale = GPLTypography.scale(this)
        val fontChanged =
            appliedFontScale != null &&
            currentFontScale != appliedFontScale

        if (fontChanged) {
            appliedFontScale = currentFontScale
            recreate()
        }
    }

    protected fun applyGlobalSystemBars() {
        val palette = GPLTheme.colors(this)

        WindowCompat.setDecorFitsSystemWindows(window, false)


        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }

        val controller = WindowInsetsControllerCompat(
            window,
            window.decorView
        )

        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars =
            Build.VERSION.SDK_INT >= 27 && !useNavyNavigationBar()

        window.decorView.setBackgroundColor(palette.background)
    }

    private fun installGlobalWindowInsets() {
        if (globalInsetsInstalled) return

        val decor = window.decorView as? FrameLayout ?: return
        val content = findViewById<View>(android.R.id.content) ?: return
        val palette = GPLTheme.colors(this)

        decor.setBackgroundColor(palette.background)

        val statusBarProtection = View(this).apply {
            setBackgroundColor(palette.navy)
            isClickable = false
            isFocusable = false
            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        val navigationColor =
            if (useNavyNavigationBar() || Build.VERSION.SDK_INT < 27) {
                palette.navy
            } else {
                palette.background
            }

        val navigationBarProtection = View(this).apply {
            setBackgroundColor(navigationColor)
            isClickable = false
            isFocusable = false
            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        decor.addView(
            statusBarProtection,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                0,
                Gravity.TOP
            )
        )

        decor.addView(
            navigationBarProtection,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                0,
                Gravity.BOTTOM
            )
        )

        statusBarProtection.bringToFront()
        navigationBarProtection.bringToFront()

        val originalLeft = content.paddingLeft
        val originalTop = content.paddingTop
        val originalRight = content.paddingRight
        val originalBottom = content.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->

            val safeInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout()
            )

            val imeBottom = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            ).bottom

            view.setPadding(
                originalLeft + safeInsets.left,
                originalTop + safeInsets.top,
                originalRight + safeInsets.right,
                originalBottom + maxOf(safeInsets.bottom, imeBottom)
            )

            view.post {
                if (view.isAttachedToWindow) {
                    updateResponsiveSize(
                        view,
                        GPLResponsive.windowSize(view)
                    )
                }
            }

            val statusParams =
                statusBarProtection.layoutParams as FrameLayout.LayoutParams

            if (statusParams.height != safeInsets.top) {
                statusParams.height = safeInsets.top
                statusBarProtection.layoutParams = statusParams
            }

            val navigationParams =
                navigationBarProtection.layoutParams as FrameLayout.LayoutParams

            if (navigationParams.height != safeInsets.bottom) {
                navigationParams.height = safeInsets.bottom
                navigationBarProtection.layoutParams = navigationParams
            }

            insets
        }

        globalInsetsInstalled = true
        ViewCompat.requestApplyInsets(content)
    }

    private fun installResponsiveSizeObserver() {
        val content = findViewById<View>(android.R.id.content) ?: return
        if (responsiveObservedView === content) return

        responsiveObservedView?.let { oldView ->
            responsiveSizeListener?.let(oldView::removeOnLayoutChangeListener)
        }

        val listener = GPLResponsive.observeSizeChanges(content) { size ->
            updateResponsiveSize(content, size)
        }

        responsiveObservedView = content
        responsiveSizeListener = listener

        content.post {
            if (content.isAttachedToWindow) {
                updateResponsiveSize(
                    content,
                    GPLResponsive.windowSize(content)
                )
            }
        }
    }

    private fun updateResponsiveSize(
        view: View,
        size: GPLResponsive.WindowSize
    ) {
        if (!view.isAttachedToWindow || view.width <= 0 || view.height <= 0) return
        if (size.widthDp <= 0f || size.heightDp <= 0f) return

        if (size != currentResponsiveSize) {
            currentResponsiveSize = size
            onResponsiveSizeChanged(size)
        }
    }

    private fun requestGlobalInsets() {
        if (!globalInsetsInstalled) return

        findViewById<View>(android.R.id.content)?.let {
            installResponsiveSizeObserver()
            ViewCompat.requestApplyInsets(it)
        }
    }
}
