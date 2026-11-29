package com.gopakpak.learn

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class WordGameActivity : GPLBaseActivity() {
    private val green get() = if (globalColors.isDark) globalColors.gold else globalColors.navy
    private val cream get() = globalColors.background
    private val ink get() = globalColors.textPrimary
    private lateinit var body: LinearLayout
    private lateinit var mode: String
    private var deck: List<QuizPair> = emptyList()
    private var index = 0
    private var score = 0
    private var locked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra("game_type") ?: "Pakpak ke Indonesia"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 0)
            setBackgroundColor(cream)
        }
        root.addView(
            GPLHeader.create(
                activity = this,
                title = mode
            )
        )
        val scroll = ScrollView(this).apply { setFillViewport(true) }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(20)) }
        scroll.addView(body)
        setupResponsiveContentWidth(scroll, body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        showQuestionCountPicker()
    }

    private fun showQuestionCountPicker() {
        body.removeAllViews()
        addCard {
            addText("Pilih Jumlah Soal", 21f, green, true)
            addText("Tentukan jumlah pertanyaan sebelum memulai permainan.", 14f, ink, false, 10)
        }
        listOf(5, 10, 15, 20).forEach { count ->
            body.addView(makeButton("$count Soal") {
                startGame(count)
            }, match(-2, 10))
        }
    }

    private fun startGame(questionCount: Int) {
        deck = LearningData.pairs.shuffled().take(questionCount)
        index = 0; score = 0
        if (deck.size < questionCount || deck.size < 4) {
            showMessage("Data Belum Mencukupi Untuk $questionCount Soal.")
            return
        }
        showQuestion()
    }

    private fun showQuestion() {
        locked = false
        body.removeAllViews()
        val pair = deck[index]
        addText("Soal ${index + 1} Dari ${deck.size}", 14f, green, true)
        val askPakpak = mode != "Indonesia ke Pakpak"
        val prompt = when {
            askPakpak -> pair.pakpak
            else -> pair.indonesia
        }
        addCard {
            addText(when (mode) {
                "Indonesia ke Pakpak" -> "Pilih Padanan Bahasa Pakpak"
                "Latihan Mencocokkan" -> "Cocokkan Kata Dengan Artinya"
                else -> "Pilih Arti Bahasa Indonesia"
            }, 14f, green, true)
            addText(prompt, 23f, ink, true, 12)
        }
        val correct = if (askPakpak) pair.indonesia else pair.pakpak
        val options = LearningData.pairs
            .map { if (askPakpak) it.indonesia else it.pakpak }
            .filter { it != correct }.distinct().shuffled().take(3) + correct
        options.shuffled().forEachIndexed { i, option ->
            val button = Button(this).apply {
                text = TextFormat.titleCase("${'A' + i}. $option")
                isAllCaps = false; textSize = GPLTypography.textSize(this@WordGameActivity, 15f); setTextColor(green)
                background = shape(globalColors.surface, 13).apply { setStroke(dp(1), globalColors.border) }
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    minHeight = dp(54)
                    elevation = dp(1).toFloat()
                setOnClickListener { if (!locked) answer(option, correct, pair) }
            }
            body.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) })
        }
    }

    private fun answer(selected: String, correct: String, pair: QuizPair) {
        locked = true
        val right = selected == correct
        if (right) score++
        addCard {
            addText(if (right) "Jawaban Benar" else "Belum Tepat", 18f, if (right) green else globalColors.error, true)
            addText("Pasangan: ${pair.pakpak} — ${pair.indonesia}", 15f, ink, true, 8)
        }
        body.addView(makeButton(if (index == deck.lastIndex) "Lihat Hasil" else "Soal Berikutnya") {
            if (index == deck.lastIndex) showResult() else { index++; showQuestion() }
        }, match(-2, 14))
    }

    private fun showResult() {
        body.removeAllViews()
        val percent = if (deck.isNotEmpty()) score * 100 / deck.size else 0
        addCard {
            addText("Latihan Selesai", 22f, green, true)
            addText("Skor $score Dari ${deck.size}", 19f, ink, true, 12)
            addText("Nilai $percent / 100", 20f, green, true, 8)
            addText("Data Diambil Dari Materi Dan Kosakata Bersama.", 14f, ink, false, 10)
        }
        body.addView(makeButton("Ulangi Dengan Soal Acak") { showQuestionCountPicker() }, match(-2, 14))
        body.addView(makeButton("Kembali") { finish() }, match(-2, 8))
    }

    private fun showMessage(message: String) { body.removeAllViews(); addText(message, 16f, ink) }
    private fun addText(value: String, size: Float, color: Int, bold: Boolean = false, top: Int = 0) {
        body.addView(TextView(this).apply {
            text = TextFormat.titleCase(value); textSize = GPLTypography.textSize(this@WordGameActivity, size); setTextColor(color)
                        setLineSpacing(dp(3).toFloat(), 1f)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }, match(-2, top))
    }
    private fun addCard(block: LinearLayout.() -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16))
            background = shape(globalColors.surface, 16).apply { setStroke(dp(1), globalColors.border) }
            block()
        }
        card.elevation = dp(2).toFloat()
        body.addView(card, match(-2, 12))
    }
    private fun LinearLayout.addText(v: String, s: Float, c: Int, b: Boolean = false, t: Int = 0) {
        addView(TextView(this@WordGameActivity).apply {
            text = TextFormat.titleCase(v); textSize = GPLTypography.textSize(this@WordGameActivity, s); setTextColor(c); if (b) typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(t) })
    }
    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = TextFormat.titleCase(label); isAllCaps = false; setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD; background = shape(globalColors.navy, 13)
        elevation = dp(2).toFloat()
        setPadding(dp(16), dp(12), dp(16), dp(12))
        setMinHeight(dp(52))
        setOnClickListener { action() }
    }
    private fun setupResponsiveContentWidth(
        scroll: ScrollView,
        content: LinearLayout
    ) {
        val maxWidth = dp(600)

        fun updateWidth() {
            val availableWidth = scroll.width
            if (availableWidth <= 0) return

            val targetWidth = minOf(maxWidth, availableWidth)
            val params = content.layoutParams
                as? android.widget.FrameLayout.LayoutParams ?: return

            if (params.width != targetWidth ||
                params.gravity != android.view.Gravity.CENTER_HORIZONTAL
            ) {
                params.width = targetWidth
                params.gravity = android.view.Gravity.CENTER_HORIZONTAL
                content.layoutParams = params
            }
        }

        scroll.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateWidth()
        }
        scroll.post { updateWidth() }
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun match(height: Int, top: Int = 0) = LinearLayout.LayoutParams(-1, height).apply { topMargin = dp(top) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
