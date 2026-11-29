package com.gopakpak.learn

import android.app.AlertDialog

import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

class GPLGameCenterActivity : GPLBaseActivity() {

    private val darkMode: Boolean
        get() = globalColors.isDark

    private val navy get() = globalColors.navy
    private val gold get() = globalColors.gold
    private val cream get() = globalColors.background
    private val ink get() = globalColors.textPrimary
    private val surface get() = globalColors.surface
    private val fontScale get() = globalFontScale

    private lateinit var body: LinearLayout
    private lateinit var coinBalanceView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        buildPage()
    }

    override fun onResume() {
        super.onResume()
        if (::coinBalanceView.isInitialized) updateCoinBalance()
    }

    private fun updateCoinBalance() {
        coinBalanceView.text = "🪙${GPLCoinManager.getBalance(this)}"
    }

    private fun buildPage() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cream)
        }

        // HEADER GLOBAL GPL
val header = GPLHeader.create(
    activity = this,
    title = "Pusat Permainan",
    darkMode = darkMode,
    fontScale = fontScale,
    showCoinBalance = true,
    onCoinClick = { showCoinHistory() },
    onCoinViewCreated = { coinBalanceView = it }
)
root.addView(header)
updateCoinBalance()

        // SCROLL CONTENT
        val scroll = ScrollView(this).apply {
            setFillViewport(true)
        }

        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(12))
        }

        // Area konten responsif: maksimal 600dp dan selalu terpusat.
        val contentFrame = FrameLayout(this)
        contentFrame.addView(
            body,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
        )

        fun updateResponsiveContentWidth() {
            val availableWidth = contentFrame.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(dp(600), availableWidth)
            val params = body.layoutParams as FrameLayout.LayoutParams

            if (params.width != targetWidth) {
                params.width = targetWidth
                params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                body.layoutParams = params
            }
        }

        contentFrame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateResponsiveContentWidth()
        }

        scroll.addView(
            contentFrame,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // Banner adaptif ditempatkan di bawah konten permainan.
        val bannerContainer = android.widget.FrameLayout(this).apply {
            visibility = android.view.View.GONE
            foregroundGravity = Gravity.CENTER
        }
        root.addView(
            bannerContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // INTRO CARD
        val intro = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(10, 27, 61),
                    Color.rgb(24, 43, 78)
                )
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), gold)
            }
        }

        val introTitle = TextView(this).apply {
            text = "GO-PAKPAK-LEARN"
            textSize = 19f * fontScale
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val introSubtitle = TextView(this).apply {
            text = TextFormat.titleCase("PUSAT PERMAINAN")
            textSize = 16f * fontScale
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(5))
        }

        val introDescription = TextView(this).apply {
            text = TextFormat.titleCase("Belajar Bahasa Pakpak Sambil Bermain")
            textSize = 12f * fontScale
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        intro.addView(introTitle)
        intro.addView(introSubtitle)
        intro.addView(introDescription)

        body.addView(intro, match(-1, -2))

        val sectionTitle = TextView(this).apply {
            text = TextFormat.titleCase("PILIH PERMAINAN")
            textSize = 13f * fontScale
            setTextColor(ink)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.05f
            setPadding(dp(4), dp(12), dp(4), dp(6))
        }

        body.addView(sectionTitle)

        // BARIS PERTAMA
        val row1 = createRow()
        row1.addView(
            createGameCard(
                "🔤",
                "Susun Kata",
                "Susun kata Bahasa Pakpak menjadi jawaban yang benar.",
                true
            ) {
                startActivity(Intent(this, GPLWordQuestActivity::class.java))
            },
            weightedCardParams()
        )

        row1.addView(
            createGameCard(
                "🔗",
                "Cocokkan Kata",
                "Cocokkan kosakata Pakpak dengan artinya.",
                true
            ) {
                startActivity(Intent(this, CocokkanKataActivity::class.java))
            },
            weightedCardParams()
        )

        body.addView(row1)

        // BARIS KEDUA
        val row2 = createRow()

        row2.addView(
            createGameCard(
                "📝",
                "Susun Kalimat",
                "Latihan melengkapi kalimat Bahasa Pakpak.",
                true
            ) {
                startActivity(Intent(this, SusunKalimatActivity::class.java))
            },
            weightedCardParams()
        )

        row2.addView(
            createGameCard(
                "🖼️",
                "Tebak Gambar",
                "Tebak nama benda dalam Bahasa Pakpak.",
                false
            ),
            weightedCardParams()
        )

        body.addView(row2)

        // BARIS KETIGA
        val row3 = createRow()

        row3.addView(
            createGameCard(
                "🧩",
                "Puzzle Gambar",
                "Belajar kosakata melalui permainan puzzle.",
                false
            ),
            weightedCardParams()
        )

        row3.addView(
            createGameCard(
                "🔎",
                "Teka-Teki",
                "Asah pengetahuan dan kosakata Bahasa Pakpak.",
                false
            ),
            weightedCardParams()
        )

        body.addView(row3)

        setContentView(root)
        contentFrame.post { updateResponsiveContentWidth() }

        GPLBannerAd.load(this, bannerContainer, GPLAdsManager.bannerAdUnitId(GPLAdsManager.BannerPlacement.GAME), this)
    }


    private fun showCoinHistory() {
        val transactions = GPLCoinManager.getTransactions(this, 50)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        val balance = TextView(this).apply {
            text = "🪙 Saldo: ${GPLCoinManager.getBalance(this@GPLGameCenterActivity)} Koin"
            textSize = 17f * fontScale
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold)
            setPadding(0, dp(4), 0, dp(14))
        }
        content.addView(balance)

        if (transactions.isEmpty()) {
            content.addView(TextView(this).apply {
                text = "Belum ada transaksi koin."
                textSize = 14f * fontScale
                setTextColor(ink)
                setPadding(0, dp(12), 0, dp(12))
            })
        } else {
            val formatter = java.text.SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                java.util.Locale.getDefault()
            )
            transactions.forEach { transaction ->
                val positive = transaction.amount >= 0
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, dp(9), 0, dp(9))
                }
                row.addView(TextView(this).apply {
                    text = transaction.description.ifBlank { "Transaksi Koin" }
                    textSize = 14f * fontScale
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(ink)
                })
                row.addView(TextView(this).apply {
                    val sign = if (positive) "+" else ""
                    text = "$sign${transaction.amount} Koin  •  ${formatter.format(java.util.Date(transaction.timestamp))}"
                    textSize = 12f * fontScale
                    setTextColor(if (positive) globalColors.success else globalColors.error)
                    setPadding(0, dp(3), 0, 0)
                })
                content.addView(row)
                val divider = View(this).apply {
                    setBackgroundColor(globalColors.border)
                }
                content.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
            }
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Riwayat Koin")
            .setView(scroll)
            .setNeutralButton("Hapus Riwayat", null)
            .setPositiveButton("Tutup", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL)?.apply {
                isEnabled = transactions.isNotEmpty()
                setOnClickListener {
                    val confirm = android.app.AlertDialog.Builder(this@GPLGameCenterActivity)
                        .setTitle("Hapus Riwayat Koin?")
                        .setMessage(
                            "Semua riwayat transaksi akan dihapus. " +
                                "Saldo Koin Global tetap aman dan tidak berubah."
                        )
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus", null)
                        .create()

                    confirm.setOnShowListener {
                        confirm.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
                            ?.setOnClickListener {
                                if (GPLCoinManager.clearTransactions(this@GPLGameCenterActivity)) {
                                    confirm.dismiss()
                                    dialog.dismiss()
                                    showCoinHistory()
                                } else {
                                    android.widget.Toast.makeText(
                                        this@GPLGameCenterActivity,
                                        "Riwayat gagal dihapus. Silakan coba lagi.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                    }
                    confirm.show()
                }
            }
        }

        dialog.show()
    }

    private fun createRow(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
    }

    private fun weightedCardParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(dp(4), dp(4), dp(4), dp(4))
        }
    }

    private fun createGameCard(
        emoji: String,
        title: String,
        description: String,
        available: Boolean,
        action: (() -> Unit)? = null
    ): LinearLayout {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumHeight = dp(142)
            setPadding(dp(8), dp(8), dp(8), dp(7))
            background = GradientDrawable().apply {
                setColor(surface)
                cornerRadius = dp(16).toFloat()
                setStroke(
                    dp(1),
                    if (available) gold else globalColors.border
                )
            }
            elevation = dp(2).toFloat()
        }

        val icon = TextView(this).apply {
            text = emoji
            textSize = GPLTypography.textSize(
                this@GPLGameCenterActivity,
                25f
            )
            gravity = Gravity.CENTER
        }

        val name = TextView(this).apply {
            text = TextFormat.titleCase(title)
            textSize = 13f * fontScale
            setTextColor(ink)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(5))
        }

        val descriptionText = TextView(this).apply {
            text = TextFormat.titleCase(description)
            textSize = 11f * fontScale
            setTextColor(ink)
            gravity = Gravity.CENTER
                        setLineSpacing(dp(2).toFloat(), 1f)
        }

        val status = TextView(this).apply {
            text = TextFormat.titleCase(if (available) "● TERSEDIA" else "SEGERA HADIR")
            textSize = 10f * fontScale
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(
                if (available) globalColors.success
                else gold
            )
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }

        card.addView(icon)
        card.addView(name)
        card.addView(descriptionText)
        card.addView(status)

        if (available && action != null) {
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { action() }
        } else {
            card.alpha = 0.90f
        }

        return card
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun match(width: Int, height: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(width, height)
    }
}
