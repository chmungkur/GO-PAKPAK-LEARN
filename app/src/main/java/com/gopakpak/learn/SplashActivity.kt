package com.gopakpak.learn

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import android.animation.AnimatorSet
import android.animation.ObjectAnimator

class SplashActivity : GPLBaseActivity() {

    override fun useNavyNavigationBar(): Boolean = true

    private val handler = Handler(Looper.getMainLooper())


    private var splashTitleAnimator: android.animation.ValueAnimator? = null
    private var splashAnimatedTitle: TextView? = null
    private var splashOriginalTitleText: String? = null
    private var splashOriginalTitleColor: Int? = null

    private class SplashWaveColorSpan(var color: Int) :
        android.text.style.CharacterStyle(),
        android.text.style.UpdateAppearance {

        override fun updateDrawState(tp: android.text.TextPaint) {
            tp.color = color
        }
    }

    private fun startSplashTitleWave(title: TextView) {
        val original = title.text.toString()
        if (original.isEmpty()) return

        val baseColor = title.currentTextColor
        val goldColor = GPLTheme.colors(this).gold
        val spannable = android.text.SpannableString(original)

        val spans = original.indices.map { index ->
            SplashWaveColorSpan(baseColor).also { span ->
                spannable.setSpan(
                    span,
                    index,
                    index + 1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        splashAnimatedTitle = title
        splashOriginalTitleText = original
        splashOriginalTitleColor = baseColor
        title.text = spannable

        splashTitleAnimator =
            android.animation.ValueAnimator.ofFloat(
                -2f,
                original.length.toFloat() + 2f
            ).apply {
                duration = 3500L
                repeatCount = android.animation.ValueAnimator.INFINITE
                interpolator = android.view.animation.LinearInterpolator()

                addUpdateListener { animation ->
                    val center = animation.animatedValue as Float

                    spans.forEachIndexed { index, span ->
                        val distance = kotlin.math.abs(index - center)
                        val strength =
                            (1f - distance / 2.4f).coerceIn(0f, 1f)

                        span.color =
                            android.animation.ArgbEvaluator().evaluate(
                                strength,
                                baseColor,
                                goldColor
                            ) as Int
                    }

                    title.invalidate()
                }

                start()
            }
    }

    private fun stopSplashTitleWave() {
        splashTitleAnimator?.cancel()
        splashTitleAnimator = null

        splashAnimatedTitle?.let { title ->
            splashOriginalTitleText?.let { title.text = it }
            splashOriginalTitleColor?.let { title.setTextColor(it) }
            title.invalidate()
        }

        splashAnimatedTitle = null
        splashOriginalTitleText = null
        splashOriginalTitleColor = null
    }

    private var splashDurationFinished = false
    private var consentFlowFinished = false
    private var navigationStarted = false

    private val openHome = Runnable {
        splashDurationFinished = true
        openHomeIfReady()
    }

    private fun openHomeIfReady() {
        if (!splashDurationFinished ||
            !consentFlowFinished ||
            navigationStarted ||
            isFinishing ||
            isDestroyed
        ) return

        navigationStarted = true

        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.splashLogo)
        val title = findViewById<TextView>(R.id.splashTitle)
        val subtitle = findViewById<TextView>(R.id.splashSubtitle)


        title.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 25f)
        )

        subtitle.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 14f)
        )

        val progress = findViewById<View>(R.id.splashProgress)

        listOf(logo, title, subtitle, progress).forEach {
            it.alpha = 0f
        }

        logo.scaleX = .78f
        logo.scaleY = .78f

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(logo, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(logo, View.SCALE_X, .78f, 1f),
                ObjectAnimator.ofFloat(logo, View.SCALE_Y, .78f, 1f),
                ObjectAnimator.ofFloat(title, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(subtitle, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(progress, View.ALPHA, 0f, 1f)
            )
            duration = 1050
            interpolator = DecelerateInterpolator()
            start()
        }

        startSplashTitleWave(title)

        // Pertahankan durasi minimal Splash 4 detik.
        handler.postDelayed(openHome, 4000L)

        // Periksa consent sebelum meminta iklan.
        GPLAdsManager.requestConsentAndInitialize(this) {
            consentFlowFinished = true
            openHomeIfReady()
        }
    }

    override fun onDestroy() {
        stopSplashTitleWave()
        handler.removeCallbacks(openHome)
        super.onDestroy()
    }
}
