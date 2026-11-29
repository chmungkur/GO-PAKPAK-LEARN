package com.gopakpak.learn

import android.content.Intent
import android.animation.ValueAnimator
import android.graphics.LinearGradient
import android.graphics.Shader
import android.view.animation.LinearInterpolator
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment

class HomeFragment : Fragment(R.layout.fragment_home) {

    private val preferences by lazy {
        requireContext().getSharedPreferences(
            "learning_progress",
            android.content.Context.MODE_PRIVATE
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHomeResponsiveWidth(view)
        applyHomeAppearance(view)
        applyHomeTypography(view)
        setupHomeButtons(view)
        updateProgress(view)

        GPLBannerAd.load(
            requireActivity(),
            view.findViewById(R.id.homeBannerContainer),
            GPLAdsManager.bannerAdUnitId(
                GPLAdsManager.BannerPlacement.MAIN
            ),
            viewLifecycleOwner
        )
    }

    override fun onResume() {
        super.onResume()
        view?.let { root ->
            updateProgress(root)
            root.findViewById<android.widget.ImageView>(R.id.btnUmpamaToday)
                ?.let { startUmpamaLampPulse(it) }
            root.findViewById<TextView>(R.id.tvHomeBrandTitle)?.post {
                if (isResumed && view != null) {
                    startTitleWave(root.findViewById(R.id.tvHomeBrandTitle))
                }
            }
        }
    }

    override fun onPause() {
        stopUmpamaLampPulse()
        stopTitleWave()
        super.onPause()
    }

    override fun onDestroyView() {
        stopUmpamaLampPulse()
        stopTitleWave()
        super.onDestroyView()
    }

    private var umpamaLampAnimator: ValueAnimator? = null
    private var animatedUmpamaLamp: android.widget.ImageView? = null

    private var titleWaveAnimator: android.animation.ValueAnimator? = null
    private var animatedTitle: TextView? = null
    private var originalTitleText: String? = null
    private var originalTitleColor: Int? = null

    private class WaveColorSpan(var color: Int) :
        android.text.style.CharacterStyle(),
        android.text.style.UpdateAppearance {

        override fun updateDrawState(tp: android.text.TextPaint) {
            tp.color = color
        }
    }

    private fun startTitleWave(title: TextView) {
        stopTitleWave()

        val original = title.text.toString()
        if (original.isEmpty()) return

        val baseColor = title.currentTextColor
        val goldColor = GPLTheme.colors(requireContext()).gold
        val spannable = android.text.SpannableString(original)

        val spans = original.indices.map { index ->
            WaveColorSpan(baseColor).also { span ->
                spannable.setSpan(
                    span,
                    index,
                    index + 1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        originalTitleText = original
        originalTitleColor = baseColor
        animatedTitle = title
        title.text = spannable

        titleWaveAnimator =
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

    private fun stopTitleWave() {
        titleWaveAnimator?.cancel()
        titleWaveAnimator = null

        animatedTitle?.let { title ->
            originalTitleText?.let { title.text = it }
            originalTitleColor?.let { title.setTextColor(it) }
            title.invalidate()
        }

        animatedTitle = null
        originalTitleText = null
        originalTitleColor = null
    }

    private fun startUmpamaLampPulse(
        lamp: android.widget.ImageView
    ) {
        if (animatedUmpamaLamp === lamp && umpamaLampAnimator?.isRunning == true) {
            return
        }

        stopUmpamaLampPulse()
        animatedUmpamaLamp = lamp

        umpamaLampAnimator = ValueAnimator.ofFloat(0.30f, 1f).apply {
            duration = 850L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()

            addUpdateListener { animator ->
                if (animatedUmpamaLamp === lamp) {
                    lamp.alpha = animator.animatedValue as Float
                }
            }
            start()
        }
    }

    private fun stopUmpamaLampPulse() {
        umpamaLampAnimator?.cancel()
        umpamaLampAnimator = null
        animatedUmpamaLamp?.alpha = 1f
        animatedUmpamaLamp = null
    }

    private fun homeShape(
        fill: Int,
        radius: Int,
        stroke: Int,
        oval: Boolean = false
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = if (oval) {
                GradientDrawable.OVAL
            } else {
                GradientDrawable.RECTANGLE
            }
            cornerRadius = if (oval) 0f else
                radius * resources.displayMetrics.density
            setColor(fill)
            setStroke(
                (resources.displayMetrics.density + 0.5f)
                    .toInt().coerceAtLeast(1),
                stroke
            )
        }
    }

    private fun setupHomeResponsiveWidth(root: View) {
        val scroll = root.findViewById<android.widget.ScrollView>(
            R.id.homeScrollContainer
        ) ?: return

        val content = scroll.getChildAt(0) as? android.widget.LinearLayout
            ?: return

        val maxWidth = (720 * resources.displayMetrics.density + 0.5f)
            .toInt()

        val updateWidth = {
            val availableWidth = scroll.width
            if (availableWidth > 0) {
                val targetWidth = minOf(maxWidth, availableWidth)
                val params = content.layoutParams as? FrameLayout.LayoutParams

                if (params != null) {
                    var changed = false

                    if (params.width != targetWidth) {
                        params.width = targetWidth
                        changed = true
                    }

                    val targetGravity =
                        android.view.Gravity.TOP or
                            android.view.Gravity.CENTER_HORIZONTAL

                    if (params.gravity != targetGravity) {
                        params.gravity = targetGravity
                        changed = true
                    }

                    if (changed) {
                        content.layoutParams = params
                    }
                }
            }
        }

        scroll.addOnLayoutChangeListener {
                _, _, _, _, _, _, _, _, _ ->
            updateWidth()
        }

        scroll.post { updateWidth() }
    }

    private fun applyHomeAppearance(root: View) {
        val palette = GPLTheme.colors(requireContext())

        root.setBackgroundColor(palette.background)

        val scroll = root.findViewById<android.widget.ScrollView>(
            R.id.homeScrollContainer
        ) ?: return
        val contentColumn =
            scroll.getChildAt(0) as? android.widget.LinearLayout ?: return

        val header =
            contentColumn.getChildAt(0) as? android.widget.LinearLayout

        header?.let {
            val titleGroup =
                it.getChildAt(1) as? android.widget.LinearLayout

            titleGroup?.let { group ->
                (group.getChildAt(0) as? TextView)
                    ?.setTextColor(palette.textPrimary)

                (group.getChildAt(1) as? TextView)
                    ?.setTextColor(palette.textSecondary)
            }
        }

        root.findViewById<android.widget.ImageView>(R.id.btnProfile)?.apply {
            imageTintList = android.content.res.ColorStateList.valueOf(
                palette.navy
            )
            background = homeShape(
                palette.surface, 16, palette.border
            )
        }

        root.findViewById<android.widget.ImageView>(R.id.btnUmpamaToday)?.apply {
            imageTintList = android.content.res.ColorStateList.valueOf(
                palette.gold
            )
            background = homeShape(
                palette.surface, 16, palette.border
            )
        }

        root.findViewById<Button>(R.id.btnSearch)?.apply {
            setTextColor(palette.textPrimary)
            background = homeShape(
                palette.surface, 16, palette.border
            )
        }

        (contentColumn.getChildAt(3) as? android.widget.LinearLayout)
            ?.apply {
                background = homeShape(
                    palette.surface, 18, palette.border
                )

                val row =
                    getChildAt(0) as? android.widget.LinearLayout

                row?.let {
                    (it.getChildAt(0) as? TextView)
                        ?.setTextColor(palette.textPrimary)

                    (it.getChildAt(1) as? TextView)
                        ?.setTextColor(palette.gold)
                }
            }

        root.findViewById<ProgressBar>(R.id.progressBelajar)?.apply {
            progressTintList = ColorStateList.valueOf(palette.gold)
            progressBackgroundTintList =
                ColorStateList.valueOf(palette.border)
        }

        (contentColumn.getChildAt(4) as? TextView)
            ?.setTextColor(palette.textPrimary)

        root.findViewById<View>(R.id.homeMenuContainer)?.apply {
            background = homeShape(
                palette.surfaceAlt, 18, palette.border
            )
        }

        val menuIds = intArrayOf(
            R.id.btnUmpama,
            R.id.btnPercakapan,
            R.id.btnKuis,
            R.id.btnTebakKata,
            R.id.btnMembacaMenulis,
            R.id.btnHistoryMenu
        )

        menuIds.forEach { id ->
            val cell =
                root.findViewById<ViewGroup>(id) ?: return@forEach

            cell.background = homeShape(
                palette.surface, 16, palette.border
            )

            if (cell.childCount > 0) {
                cell.getChildAt(0).background = homeShape(
                    if (palette.isDark) {
                        android.graphics.Color.rgb(248, 246, 237)
                    } else {
                        palette.surfaceAlt
                    },
                    18,
                    if (palette.isDark) palette.gold
                    else palette.border,
                    true
                )
            }

            for (i in 0 until cell.childCount) {
                val child = cell.getChildAt(i)
                if (child is TextView) {
                    child.setTextColor(palette.textPrimary)
                }
            }
        }
    }

    private fun applyHomeTypography(root: View) {
        val context = requireContext()
        val density = resources.displayMetrics.scaledDensity

        fun scaleText(view: View) {
            if (view is TextView && view.id != R.id.btnProfile && view.id != R.id.tvHomeBrandTitle) {
                val currentSp = view.textSize / density
                view.setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    GPLTypography.textSize(context, currentSp)
                )
            }

            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    scaleText(view.getChildAt(i))
                }
            }
        }

        scaleText(root)

        root.findViewById<TextView>(R.id.tvHomeBrandTitle)?.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(context, 18f)
        )
    }

    private fun setupHomeButtons(root: View) {
        root.findViewById<View>(R.id.btnUmpama)
            ?.setOnClickListener { openUmpama() }

        root.findViewById<View>(R.id.btnPercakapan)
            ?.setOnClickListener { openMenu("percakapan") }

        root.findViewById<View>(R.id.btnKuis)
            ?.setOnClickListener { openMenu("kuis") }

        root.findViewById<View>(R.id.btnTebakKata)
            ?.setOnClickListener { openMenu("tebak") }

        root.findViewById<View>(R.id.btnMembacaMenulis)
            ?.setOnClickListener { openMenu("menulis") }

        root.findViewById<View>(R.id.btnHistoryMenu)
            ?.setOnClickListener {
                startActivity(
                    Intent(requireContext(), GPLGameCenterActivity::class.java)
                )
            }

        root.findViewById<Button>(R.id.btnSearch)
            ?.setOnClickListener { openHub("search") }

        root.findViewById<View>(R.id.btnUmpamaToday)
            ?.setOnClickListener { openUmpamaHariIni() }

        root.findViewById<View>(R.id.btnProfile)
            ?.setOnClickListener { openHub("profile") }
    }

    private fun updateProgress(root: View) {
        val total = 7

        val completed = (0 until 6).count {
            preferences.getBoolean("completed_$it", false)
        } + if (
            preferences.getBoolean("completed_animals", false)
        ) 1 else 0

        val percentage = completed * 100 / total

        root.findViewById<ProgressBar>(R.id.progressBelajar)
            ?.progress = percentage

        root.findViewById<TextView>(R.id.tvProgressText)?.text =
            TextFormat.titleCase(
                if (completed == 0) {
                    "Ayo mulai perjalananmu!"
                } else {
                    "$completed/$total materi • $percentage%"
                }
            )

        root.findViewById<TextView>(R.id.tvGreeting)?.text =
            TextFormat.titleCase(
                "Halo, ${GPLStore.profileName(requireContext())}!"
            )
    }

    private fun openHub(page: String) {
        startActivity(
            Intent(requireContext(), GPLHubActivity::class.java)
                .putExtra("hub_page", page)
        )
    }

    private fun openMenu(key: String) {
        startActivity(
            Intent(requireContext(), MenuActivity::class.java)
                .putExtra("menu_key", key)
        )
    }

    private fun openUmpamaHariIni() {
        startActivity(
            Intent(requireContext(), UmpamaActivity::class.java)
                .putExtra("umpama_hari_ini", true)
        )
    }

    private fun openUmpama() {
        GPLStore.addHistory(
            requireContext(),
            "Umpama",
            "Kumpulan Umpama Pakpak"
        )

        startActivity(
            Intent(requireContext(), UmpamaActivity::class.java)
        )
    }
}
