package com.gopakpak.learn

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment

class LessonFragment : Fragment(R.layout.activity_lesson) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pageRoot = view as LinearLayout
        if (pageRoot.childCount == 0) return

        pageRoot.removeViewAt(0)

        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val padding = dp(20)
            setPadding(padding, padding, padding, padding)
        }

        while (pageRoot.childCount > 0) {
            val child = pageRoot.getChildAt(0)
            pageRoot.removeViewAt(0)
            content.addView(child, child.layoutParams)
        }

        pageRoot.setPadding(0, 0, 0, 0)
        pageRoot.setBackgroundColor(GPLTheme.colors(requireContext()).background)

        pageRoot.addView(GPLHeader.create(requireActivity(), "GO PAKPAK LEARN"))

        pageRoot.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        setupResponsiveContentWidth(pageRoot, content)

        val bannerContainer = FrameLayout(requireContext()).apply {
            minimumHeight = dp(50)
            foregroundGravity = Gravity.CENTER
        }

        pageRoot.addView(
            bannerContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        GPLBannerAd.load(
            requireActivity(),
            bannerContainer,
            GPLAdsManager.bannerAdUnitId(
                GPLAdsManager.BannerPlacement.PELAJARAN_DASAR
            ),
            viewLifecycleOwner
        )

        val colors = GPLTheme.colors(requireContext())

        (content.getChildAt(0) as? TextView)?.apply {
            setTextColor(colors.textPrimary)
            setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                GPLTypography.textSize(requireContext(), 24f)
            )
        }

        (content.getChildAt(1) as? TextView)?.apply {
            setTextColor(colors.textSecondary)
            setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                GPLTypography.textSize(requireContext(), 14f)
            )
        }

        val container = content.findViewById<LinearLayout>(R.id.containerLesson)

        val categories = listOf(
            "Kosakata Dasar",
            "Salam dan Sapaan",
            "Nama Hewan",
            "Angka dan Bilangan",
            "Keluarga",
            "Tata Bahasa",
            "Kalimat Sederhana"
        )

        categories.forEachIndexed { index, category ->
            val item = TextView(requireContext()).apply {
                text = TextFormat.titleCase(category)
                textSize = GPLTypography.textSize(requireContext(), 15f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (colors.isDark) colors.gold else colors.navy)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                minHeight = dp(56)

                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = dp(16).toFloat()
                    setColor(colors.surface)
                    setStroke(dp(1), colors.border)
                }

                elevation = dp(2).toFloat()
                isClickable = true
                isFocusable = true

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(9)
                    leftMargin = dp(6)
                    rightMargin = dp(6)
                }
            }

            item.setOnClickListener {
                val intent = android.content.Intent(
                    requireContext(),
                    LessonDetailActivity::class.java
                ).apply {
                    putExtra("lesson_index", index)
                    putExtra("lesson_category", category)
                }
                startActivity(intent)
            }

            container.addView(item)
        }
    }


    private fun setupResponsiveContentWidth(
        parent: LinearLayout,
        content: LinearLayout
    ) {
        val maxWidth = dp(720)

        fun updateWidth() {
            val availableWidth = parent.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(maxWidth, availableWidth)
            val params = content.layoutParams as? LinearLayout.LayoutParams
                ?: return

            if (
                params.width != targetWidth ||
                params.gravity != Gravity.CENTER_HORIZONTAL
            ) {
                params.width = targetWidth
                params.gravity = Gravity.CENTER_HORIZONTAL
                content.layoutParams = params
            }
        }

        parent.addOnLayoutChangeListener {
                _, _, _, _, _, _, _, _, _ ->
            updateWidth()
        }

        parent.post { updateWidth() }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
