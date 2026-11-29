package com.gopakpak.learn

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.app.AlertDialog
import org.json.JSONObject

class UmpamaActivity : GPLBaseActivity() {


    private lateinit var listContainer: LinearLayout
    private lateinit var searchInput: GPLSearchField
    private lateinit var countText: TextView

    private var allUmpama: List<UmpamaItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_umpama)

        val root = findViewById<LinearLayout>(R.id.umpamaRoot)
        root.setBackgroundColor(globalColors.background)
        root.addView(
            GPLHeader.create(this, "GO PAKPAK LEARN"),
            0
        )

        listContainer = findViewById(R.id.containerUmpama)
        searchInput = findViewById(R.id.inputSearchUmpama)
        countText = findViewById(R.id.tvUmpamaCount)

        // Batasi lebar konten dan sesuaikan saat ukuran jendela berubah.
        val umpamaScroll = findViewById<ScrollView>(R.id.umpamaScroll)
        val umpamaContent = findViewById<LinearLayout>(R.id.umpamaContent)
        val updateContentWidth = {
            val availableWidth = umpamaScroll.width
            if (availableWidth > 0) {
                val targetWidth = minOf(dp(600), availableWidth)
                val params = umpamaContent.layoutParams
                if (params.width != targetWidth) {
                    params.width = targetWidth
                    umpamaContent.layoutParams = params
                }
            }
        }

        umpamaScroll.addOnLayoutChangeListener {
                _, _, _, _, _, _, _, _, _ ->
            updateContentWidth()
        }
        umpamaScroll.post { updateContentWidth() }

        applyAppearance()
        loadUmpama()

        if (intent.getBooleanExtra("umpama_hari_ini", false)) {
            findViewById<TextView>(R.id.tvUmpamaTitle).text =
                "UMPAMA HARI INI"
            findViewById<TextView>(R.id.tvUmpamaDescription).text =
                "Pesan kearifan Pakpak untuk direnungkan hari ini."
            searchInput.visibility = View.GONE
            countText.visibility = View.GONE
            showDailyUmpama()
        } else {
            setupSearch()
            showUmpama(allUmpama)
        }
    }

    private fun applyAppearance() {
        findViewById<TextView>(R.id.tvUmpamaTitle).apply {
            setTextColor(globalColors.textPrimary)
            setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                GPLTypography.textSize(this@UmpamaActivity, 24f)
            )
        }

        findViewById<TextView>(R.id.tvUmpamaDescription).apply {
            setTextColor(globalColors.textSecondary)
            setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                GPLTypography.textSize(this@UmpamaActivity, 14f)
            )
        }

        searchInput.apply {
            setSearchLabel("Cari umpama atau artinya...")
            setSearchColors(
                fill = globalColors.surface,
                border = globalColors.border,
                active = globalColors.gold,
                text = globalColors.textPrimary,
                secondary = globalColors.textSecondary
            )
        }

        countText.setTextColor(globalColors.gold)
        countText.setTextSize(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            GPLTypography.textSize(this, 12f)
        )
    }

    private fun loadUmpama() {
        allUmpama = UmpamaRepository.load(this)
    }

    private fun setupSearch() {
        searchInput.setOnDebouncedQueryListener(160L) { query ->
            val filtered = if (query.isBlank()) {
                allUmpama
            } else {
                allUmpama.filter {
                    it.pakpak.contains(query, ignoreCase = true) ||
                        it.artiIndonesia.contains(query, ignoreCase = true)
                }
            }

            showUmpama(filtered)
        }
    }

    private fun showUmpama(items: List<UmpamaItem>) {
        listContainer.removeAllViews()

        countText.text = if (items.size == allUmpama.size) {
            "${items.size} Umpama tersedia"
        } else {
            "${items.size} hasil ditemukan"
        }

        if (items.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Umpama tidak ditemukan.\nCoba kata pencarian lainnya."
                setTextColor(globalColors.textSecondary)
                textSize = GPLTypography.textSize(this@UmpamaActivity, 14f)
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(30), dp(20), dp(30))
            }
            listContainer.addView(empty)
            return
        }

        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    dp(if (intent.getBooleanExtra("umpama_hari_ini", false)) 20 else 15),
                    dp(if (intent.getBooleanExtra("umpama_hari_ini", false)) 20 else 13),
                    dp(if (intent.getBooleanExtra("umpama_hari_ini", false)) 20 else 15),
                    dp(if (intent.getBooleanExtra("umpama_hari_ini", false)) 20 else 13)
                )
                background = roundedBackground(
                    globalColors.surface,
                    globalColors.gold.takeIf {
                        intent.getBooleanExtra("umpama_hari_ini", false)
                    } ?: globalColors.border,
                    if (intent.getBooleanExtra("umpama_hari_ini", false)) 20 else 16
                )
                isClickable = true
                isFocusable = true
                contentDescription = "Umpama ${item.pakpak}. Ketuk untuk melihat arti."
            }

            val pakpakText = TextView(this).apply {
                text = item.pakpak
                setTextColor(
                    if (globalColors.isDark) globalColors.gold
                    else globalColors.navy
                )
                textSize = GPLTypography.textSize(
                    this@UmpamaActivity,
                    if (intent.getBooleanExtra("umpama_hari_ini", false)) 22f else 16f
                )
                setLineSpacing(dp(3).toFloat(), 1f)
                typeface = Typeface.DEFAULT_BOLD
            }

            val meaningText = TextView(this).apply {
                text = item.artiIndonesia
                setTextColor(globalColors.textSecondary)
                textSize = GPLTypography.textSize(
                    this@UmpamaActivity,
                    if (intent.getBooleanExtra("umpama_hari_ini", false)) 15f else 13f
                )
                setLineSpacing(dp(2).toFloat(), 1f)
            }

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val favoriteKey = "u:${item.id}"

            val star = TextView(this).apply {
                text = if (GPLStore.isFavorite(this@UmpamaActivity, favoriteKey))
                    "★" else "☆"
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(globalColors.gold)
                setPadding(dp(10), 0, 0, 0)
                contentDescription = "Simpan Umpama ke Favorite"
            }

            star.setOnClickListener {
                val added = GPLStore.toggleFavorite(
                    this@UmpamaActivity, favoriteKey
                )
                star.text = if (added) "★" else "☆"
                android.widget.Toast.makeText(
                    this@UmpamaActivity,
                    if (added) "Ditambahkan ke Favorite"
                    else "Dihapus dari Favorite",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }

            header.addView(
                pakpakText,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            header.addView(star)
            card.addView(header)

            card.addView(
                meaningText,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(5)
                }
            )

            card.setOnClickListener {
                showDetail(item)
            }

            listContainer.addView(
                card,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(9)
                }
            )
        }
    }

    private fun showDailyUmpama() {
        if (allUmpama.isEmpty()) {
            showUmpama(emptyList())
            return
        }

        val calendar = java.util.Calendar.getInstance()
        val dateKey =
            calendar.get(java.util.Calendar.YEAR) * 372 +
            calendar.get(java.util.Calendar.MONTH) * 31 +
            calendar.get(java.util.Calendar.DAY_OF_MONTH)

        val index = Math.floorMod(dateKey, allUmpama.size)
        val item = allUmpama[index]

        showUmpama(listOf(item))

        // Header khusus pesan harian.
        val dailyHeader = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = roundedBackground(
                globalColors.surfaceAlt,
                globalColors.border,
                20
            )
        }

        val emblem = TextView(this).apply {
            text = "✦"
            gravity = Gravity.CENTER
            textSize = 30f
            setTextColor(globalColors.gold)
        }

        val label = TextView(this).apply {
            text = "P E S A N   H A R I   I N I"
            gravity = Gravity.CENTER
            textSize = GPLTypography.textSize(this@UmpamaActivity, 11f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.gold)
        }

        val date = TextView(this).apply {
            text = java.text.SimpleDateFormat(
                "EEEE, d MMMM yyyy",
                java.util.Locale("id", "ID")
            ).format(java.util.Date())
            gravity = Gravity.CENTER
            textSize = GPLTypography.textSize(this@UmpamaActivity, 12f)
            setTextColor(globalColors.textSecondary)
            setPadding(0, dp(7), 0, 0)
        }

        dailyHeader.addView(emblem)
        dailyHeader.addView(label)
        dailyHeader.addView(date)

        listContainer.addView(dailyHeader, 0,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
        )

        // Kartu renungan dengan penjelasan yang tetap sama.
        val reflectionCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(16), dp(17), dp(18))
            background = roundedBackground(
                globalColors.surfaceAlt,
                globalColors.border,
                18
            )
        }

        val reflectionTitle = TextView(this).apply {
            text = "✧  RENUNGAN HARI INI"
            setTextColor(globalColors.gold)
            textSize = GPLTypography.textSize(this@UmpamaActivity, 12f)
            typeface = Typeface.DEFAULT_BOLD
        }

        val explanation = TextView(this).apply {
            text = "Umpama merupakan warisan kearifan masyarakat Pakpak yang mengandung nasihat, pengalaman, dan nilai-nilai kehidupan. Setiap umpama mengajak kita untuk belajar memahami kehidupan, menjaga sikap, menghargai sesama, serta mengambil pelajaran dari setiap pengalaman. Jadikan pesan hari ini sebagai bahan renungan dan pedoman dalam menjalani kehidupan."
            setTextColor(globalColors.textSecondary)
            gravity = Gravity.CENTER
            textSize = GPLTypography.textSize(this@UmpamaActivity, 14f)
            setLineSpacing(dp(4).toFloat(), 1f)
        }

        reflectionCard.addView(reflectionTitle)
        reflectionCard.addView(
            explanation,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        )

        listContainer.addView(
            reflectionCard,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(5)
                bottomMargin = dp(12)
            }
        )
    }

    private fun showDetail(item: UmpamaItem) {
        GPLStore.addHistory(
            this,
            "Umpama",
            item.pakpak
        )

        val message = TextView(this).apply {
            text = item.artiIndonesia
            setTextColor(globalColors.textPrimary)
            textSize = GPLTypography.textSize(this@UmpamaActivity, 15f)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(24), dp(8), dp(24), dp(18))
        }

        AlertDialog.Builder(this)
            .setTitle(item.pakpak)
            .setView(message)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun roundedBackground(
        fill: Int,
        stroke: Int,
        radius: Int
    ) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radius).toFloat()
        setColor(fill)
        setStroke(dp(1), stroke)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
