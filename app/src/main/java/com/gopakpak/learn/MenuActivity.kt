package com.gopakpak.learn

import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MenuActivity : GPLBaseActivity() {

    private lateinit var container: LinearLayout

    private val forestGreen get() = if (globalColors.isDark) globalColors.gold else globalColors.navy

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)
        val pageRoot = findViewById<android.view.ViewGroup>(android.R.id.content)
            .getChildAt(0) as LinearLayout
        pageRoot.removeViewAt(0)
        pageRoot.addView(
            GPLHeader.create(
                activity = this,
                title = "GO PAKPAK LEARN"
            ),
            0
        )

        val menuScrollView = pageRoot.getChildAt(1) as android.widget.ScrollView
        val menuContent = menuScrollView.getChildAt(0) as LinearLayout
        setupResponsiveContentWidth(menuScrollView, menuContent)

        val key = intent.getStringExtra("menu_key") ?: ""
        val allowedKeys = setOf(
            "percakapan", "kuis", "tebak", "menulis",
            "pengaturan", "tentang"
        )
        if (key !in allowedKeys) {
            finish()
            return
        }

        val bannerPlacement = when (key) {
            "percakapan" -> GPLAdsManager.BannerPlacement.PERCAKAPAN
            "kuis" -> GPLAdsManager.BannerPlacement.KUIS
            "tebak" -> GPLAdsManager.BannerPlacement.TEBAK_ARTI
            "menulis" -> GPLAdsManager.BannerPlacement.BACA_TULIS
            else -> null
        }

        if (bannerPlacement != null) {
            val bannerContainer = android.widget.FrameLayout(this).apply {
                minimumHeight = dp(50)
                foregroundGravity = android.view.Gravity.CENTER
            }
            pageRoot.addView(
                bannerContainer,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            GPLBannerAd.load(
                this,
                bannerContainer,
                GPLAdsManager.bannerAdUnitId(bannerPlacement),
                this
            )
        }

        val title = findViewById<TextView>(R.id.tvJudulMenu)
        val description = findViewById<TextView>(R.id.tvDeskripsiMenu)

        // Terapkan tema dan tipografi global pada halaman Menu.
        pageRoot.setBackgroundColor(globalColors.background)

        title.setTextColor(globalColors.textPrimary)
        title.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 24f)
        )

        description.setTextColor(globalColors.textSecondary)
        description.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 14f)
        )



        container = findViewById(R.id.containerMenu)



        val page = getPage(key)

        title.text = TextFormat.titleCase(page.first)
        description.text = TextFormat.titleCase(page.second)


        page.third.forEach { item ->
            addMenuItem(key, page.first, item)
        }
    }

    private fun getPage(key: String): Triple<String, String, List<String>> {
        return when (key) {
            "percakapan" -> Triple(
                "Percakapan Sehari-hari",
                "Pelajari contoh percakapan dalam berbagai situasi.",
                listOf(
                    "Perkenalan",
                    "Percakapan Keluarga",
                    "Percakapan di Rumah",
                    "Percakapan di Pasar",
                    "Aktivitas Sehari-hari"
                )
            )

            "kuis" -> Triple(
                "Kuis Kosakata",
                "Uji pemahaman bahasa Pakpak.",
                listOf(
                    "Kuis Pilihan Ganda",
                    "Latihan Pemahaman",
                    "Hasil dan Nilai"
                )
            )

            "tebak" -> Triple(
                "Tebak Arti Kata",
                "Latihan mencocokkan kata Pakpak dan bahasa Indonesia.",
                listOf(
                    "Pakpak ke Indonesia",
                    "Indonesia ke Pakpak",
                    "Latihan Mencocokkan"
                )
            )

            "menulis" -> Triple(
                "Membaca dan Menulis",
                "Latih kemampuan membaca dan menulis bahasa Pakpak.",
                listOf(
                    "Membaca Kosakata",
                    "Menyalin Kata",
                    "Melengkapi Kalimat",
                    "Menyusun Kalimat"
                )
            )

            "pengaturan" -> Triple(
                "Pengaturan",
                "Atur pengalaman penggunaan aplikasi.",
                listOf(
                    "Pengaturan Notifikasi",
                    "Pengaturan Suara",
                    "Penyimpanan dan Sinkronisasi"
                )
            )

            "tentang" -> Triple(
                "Tentang Aplikasi",
                "Informasi mengenai GO PAKPAK LEARN.",
                listOf(
                    "Profil Aplikasi",
                    "Kebijakan Privasi",
                    "Syarat dan Ketentuan",
                    "Penggunaan Data dan Izin",
                    "Lisensi Sumber Terbuka",
                    "Versi Aplikasi",
                    "Kontak Pengembang",
                    "Bantuan dan Laporkan Masalah"
                )
            )

            else -> Triple(
                "GO PAKPAK LEARN",
                "Selamat datang.",
                emptyList()
            )
        }
    }

    private fun addMenuItem(
        menuKey: String,
        parentTitle: String,
        label: String
    ) {
        val compactLearningMenu = menuKey in setOf(
            "percakapan", "kuis", "tebak", "menulis"
        )

        val card = TextView(this).apply {
            text = TextFormat.titleCase(label)
            textSize = GPLTypography.textSize(this@MenuActivity, 15f)
            setTextColor(forestGreen)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(if (compactLearningMenu) 10 else 16), dp(14), dp(if (compactLearningMenu) 10 else 16))
            minHeight = dp(if (compactLearningMenu) 56 else 64)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(globalColors.surface)
                setStroke(dp(1), globalColors.border)
            }
            isClickable = true
            isFocusable = true
        }

        card.setOnClickListener {
            val intent = Intent(
                this,
                SubmenuDetailActivity::class.java
            )

            intent.putExtra("menu_key", menuKey)
            intent.putExtra("parent_title", parentTitle)
            intent.putExtra("submenu_title", label)

            startActivity(intent)
        }

        container.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(if (compactLearningMenu) 8 else 10)
                if (compactLearningMenu) {
                    leftMargin = dp(6)
                    rightMargin = dp(6)
                }
            }
        )
    }

    private fun setupResponsiveContentWidth(
        parent: android.widget.ScrollView,
        content: LinearLayout
    ) {
        val maxWidth = dp(600)

        fun updateWidth() {
            val availableWidth = parent.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(maxWidth, availableWidth)
            val params = content.layoutParams as? android.widget.FrameLayout.LayoutParams
                ?: return

            if (params.width != targetWidth ||
                params.gravity != Gravity.CENTER_HORIZONTAL
            ) {
                params.width = targetWidth
                params.gravity = Gravity.CENTER_HORIZONTAL
                content.layoutParams = params
            }
        }

        parent.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateWidth()
        }
        parent.post { updateWidth() }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
