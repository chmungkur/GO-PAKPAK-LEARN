package com.gopakpak.learn

import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class QuizActivity : GPLBaseActivity() {

    private val preferences by lazy {
        getSharedPreferences("quiz_results", MODE_PRIVATE)
    }

    private val forestGreen get() = if (globalColors.isDark) globalColors.gold else globalColors.navy
    private val cream get() = globalColors.background
    private val darkText get() = globalColors.textPrimary
    private val secondaryText get() = globalColors.textSecondary

    private lateinit var content: LinearLayout
    private lateinit var screenTitle: TextView
    private lateinit var quizType: String
    private var questions: List<QuizQuestion> = emptyList()
    private var questionIndex = 0
    private var score = 0
    private var answered = false

    private data class QuizQuestion(
        val pair: QuizPair,
        val askPakpak: Boolean,
        val options: List<String>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        quizType = intent.getStringExtra("quiz_type") ?: "Kuis Pilihan Ganda"
        buildBaseScreen()

        when (quizType) {
            "Hasil dan Nilai" -> showResults()
            "Latihan Pemahaman" -> showQuestionCountPicker(true)
            else -> showQuestionCountPicker(false)
        }
    }

    private fun buildBaseScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cream)
            setPadding(0, 0, 0, 0)
        }

        val header = GPLHeader.create(
            activity = this,
            title = quizType,
            onTitleCreated = { screenTitle = it }
        )
        page.addView(header)

        val scroll = ScrollView(this).apply {
            setFillViewport(true)
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
        }
        scroll.addView(content)
        setupResponsiveContentWidth(scroll, content)
        page.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        setContentView(page)
    }

    private fun showQuestionCountPicker(comprehensionMode: Boolean) {
        screenTitle.text = TextFormat.titleCase(quizType)
        content.removeAllViews()
        addCard {
            addText("Pilih Jumlah Soal", 21f, forestGreen, bold = true)
            addText("Tentukan jumlah pertanyaan sebelum memulai kuis.", 14f, secondaryText, top = 10)
        }
        listOf(5, 10, 15, 20).forEach { count ->
            content.addView(
                makeButton("$count Soal") {
                    startQuiz(comprehensionMode, count)
                },
                matchParams(-2, top = 10)
            )
        }
    }

    private fun startQuiz(comprehensionMode: Boolean, questionCount: Int) {
        screenTitle.text = TextFormat.titleCase(quizType)
        if (LearningData.pairs.size < questionCount || LearningData.pairs.size < 4) {
            showMessage("Materi Belum Mencukupi Untuk $questionCount Soal.")
            return
        }

        questionIndex = 0
        score = 0
        answered = false

        val selectedPairs = LearningData.pairs.shuffled().take(questionCount)
        questions = selectedPairs.map { pair ->
            val askPakpak = if (comprehensionMode) {
                true
            } else {
                listOf(true, false).random()
            }

            val correctAnswer = if (askPakpak) pair.indonesia else pair.pakpak
            val distractors = LearningData.pairs
                .map { if (askPakpak) it.indonesia else it.pakpak }
                .filter { it != correctAnswer }
                .distinct()
                .shuffled()
                .take(3)

            QuizQuestion(
                pair = pair,
                askPakpak = askPakpak,
                options = (distractors + correctAnswer).shuffled()
            )
        }

        showQuestion()
    }

    private fun showQuestion() {
        content.removeAllViews()
        answered = false

        val question = questions[questionIndex]
        addText(
            "Pertanyaan ${questionIndex + 1} Dari ${questions.size}",
            14f,
            secondaryText,
            bold = true
        )
        addProgressBar()

        addCard {
            addText(
                if (question.askPakpak) "Apa Arti Kalimat Pakpak Berikut?" 
                else "Pilih Kalimat Pakpak Yang Sesuai.",
                14f,
                secondaryText,
                bold = true
            )

            val prompt = if (question.askPakpak) {
                question.pair.pakpak
            } else {
                question.pair.indonesia
            }
            addText(prompt, 21f, darkText, bold = true, top = 12)
        }

        question.options.forEachIndexed { index, option ->
            val optionButton = Button(this).apply {
                text = TextFormat.titleCase("${'A' + index}. $option")
                textSize = GPLTypography.textSize(this@QuizActivity, 15f)
                setTextColor(globalColors.textPrimary)
                typeface = Typeface.DEFAULT_BOLD
                isAllCaps = false
                background = rounded(globalColors.surface, dp(12)).apply {
                    setStroke(dp(1), globalColors.border)
                }
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setMinHeight(dp(54))
                setOnClickListener {
                    if (!answered) checkAnswer(option, question)
                }
            }
            content.addView(
                optionButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(9)
                }
            )
        }
    }

    private fun checkAnswer(selected: String, question: QuizQuestion) {
        answered = true
        val correctAnswer = if (question.askPakpak) {
            question.pair.indonesia
        } else {
            question.pair.pakpak
        }
        val isCorrect = selected == correctAnswer
        if (isCorrect) score++

        addCard {
            addText(
                if (isCorrect) "Jawaban Benar!" else "Belum Tepat",
                17f,
                if (isCorrect) forestGreen else globalColors.error,
                bold = true
            )
            addText(
                "Jawaban Yang Tepat: ${TextFormat.titleCase(correctAnswer)}",
                14f,
                darkText,
                top = 8
            )
            addText(
                "Pasangan Arti: ${TextFormat.titleCase(question.pair.pakpak)} — ${TextFormat.titleCase(question.pair.indonesia)}",
                13f,
                secondaryText,
                top = 8
            )
        }

        val next = makeButton(
            if (questionIndex == questions.lastIndex) "Lihat Hasil" else "Pertanyaan Berikutnya"
        ) {
            if (questionIndex == questions.lastIndex) {
                saveResult()
                showFinalScore()
            } else {
                questionIndex++
                showQuestion()
            }
        }
        content.addView(
            next,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        )
    }

    private fun showFinalScore() {
        content.removeAllViews()
        val total = questions.size
        val percent = score * 100 / total

        addCard {
            addText("Kuis Selesai!", 22f, forestGreen, bold = true)
            addText("$score Dari $total Jawaban Benar", 18f, darkText, bold = true, top = 14)
            addText("Nilai: $percent / 100", 20f, forestGreen, bold = true, top = 10)
            addText(
                when {
                    percent >= 80 -> "Hebat! Terus Pertahankan Kemampuanmu."
                    percent >= 60 -> "Bagus! Terus Berlatih Agar Lebih Lancar."
                    else -> "Jangan Menyerah. Coba Lagi Dan Tingkatkan Pemahamanmu."
                },
                14f,
                secondaryText,
                top = 12
            )
        }

        content.addView(
            makeButton("Ulangi Kuis") {
                showQuestionCountPicker(quizType == "Latihan Pemahaman")
            },
            matchParams(-2, top = 14)
        )
        content.addView(
            makeButton("Lihat Hasil Dan Nilai") { showResults() },
            matchParams(-2, top = 10)
        )
        content.addView(
            makeButton("Kembali Ke Menu") { finish() },
            matchParams(-2, top = 10)
        )
    }

    private fun saveResult() {
        val total = questions.size
        val percent = score * 100 / total
        val attempts = preferences.getInt("attempts", 0) + 1
        val best = maxOf(preferences.getInt("best_score", 0), percent)
        val oldHistory = preferences.getString("score_history", "") ?: ""
        val history = (oldHistory.split(",").filter { it.isNotBlank() } + percent.toString())
            .takeLast(5)
            .joinToString(",")

        preferences.edit()
            .putString("score_history", history)
            .putInt("attempts", attempts)
            .putInt("last_score", percent)
            .putInt("last_correct", score)
            .putInt("last_total", total)
            .putInt("best_score", best)
            .putString("last_type", quizType)
            .apply()
        GPLStore.addHistory(this, "Kuis", quizType, "Nilai $percent/100")
    }

    private fun showResults() {
        screenTitle.text = TextFormat.titleCase("Hasil dan Nilai")
        content.removeAllViews()

        val attempts = preferences.getInt("attempts", 0)
        val lastScore = preferences.getInt("last_score", 0)
        val lastCorrect = preferences.getInt("last_correct", 0)
        val lastTotal = preferences.getInt("last_total", 0)
        val bestScore = preferences.getInt("best_score", 0)
        val lastType = preferences.getString("last_type", "Belum Ada Kuis")
        val history = preferences.getString("score_history", "") ?: ""
        val historyValues = history.split(",").filter { it.isNotBlank() }

        addCard {
            addText("Ringkasan Hasil Belajar", 20f, forestGreen, bold = true)
            addStat("Jumlah Percobaan", attempts.toString())
            addStat("Nilai Terakhir", "$lastScore / 100")
            addStat("Jawaban Benar Terakhir", "$lastCorrect Dari $lastTotal")
            addStat("Nilai Terbaik", "$bestScore / 100")
            addStat("Kuis Terakhir", TextFormat.titleCase(lastType ?: "Belum Ada Kuis"))

            addText("Riwayat Lima Nilai Terakhir", 14f, secondaryText, bold = true, top = 16)

            if (historyValues.isEmpty()) {
                addText("Belum Ada Riwayat", 14f, secondaryText, top = 8)
            } else {
                val historyRow = LinearLayout(this@QuizActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                }

                historyValues.forEach { value ->
                    val scoreBox = TextView(this@QuizActivity).apply {
                        text = "$value/100"
                        textSize = GPLTypography.textSize(this@QuizActivity, 13f)
                        setTextColor(globalColors.textPrimary)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(10), dp(8), dp(10))
                        background = rounded(globalColors.surfaceAlt, dp(9)).apply {
                            setStroke(dp(1), globalColors.border)
                        }
                    }

                    historyRow.addView(
                        scoreBox,
                        LinearLayout.LayoutParams(0, -2, 1f).apply {
                            marginEnd = dp(6)
                        }
                    )
                }

                addView(
                    historyRow,
                    LinearLayout.LayoutParams(-1, -2).apply {
                        topMargin = dp(8)
                    }
                )
            }
        }

        if (attempts == 0) {
            addText(
                "Belum Ada Hasil Kuis. Selesaikan Kuis Pertamamu Untuk Melihat Nilai.",
                14f,
                secondaryText,
                top = 12
            )
        }

        content.addView(
            makeButton("Mulai Kuis Pilihan Ganda") {
                quizType = "Kuis Pilihan Ganda"
                showQuestionCountPicker(false)
            },
            matchParams(-2, top = 14)
        )
        content.addView(
            makeButton("Latihan Pemahaman") {
                quizType = "Latihan Pemahaman"
                showQuestionCountPicker(true)
            },
            matchParams(-2, top = 10)
        )
        content.addView(
            makeButton("Kembali Ke Menu") { finish() },
            matchParams(-2, top = 10)
        )
    }

    private fun addStat(label: String, value: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val left = TextView(this).apply {
            text = TextFormat.titleCase(label)
            textSize = GPLTypography.textSize(this@QuizActivity, 14f)
            setTextColor(secondaryText)
        }
        row.addView(left, LinearLayout.LayoutParams(0, -2, 1f))
        val right = TextView(this).apply {
            text = TextFormat.titleCase(value)
            textSize = GPLTypography.textSize(this@QuizActivity, 15f)
            setTextColor(darkText)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
        }
        row.addView(right)
        content.addView(row)
    }

    private fun showMessage(message: String) {
        content.removeAllViews()
        addText(message, 16f, darkText)
    }

    private fun addProgressBar() {
        val track = View(this).apply {
            background = rounded(globalColors.border, dp(20))
        }
        val filled = View(this).apply {
            background = rounded(forestGreen, dp(20))
        }
        val progress = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(filled, LinearLayout.LayoutParams(0, dp(7), questionIndex + 1f))
            addView(track, LinearLayout.LayoutParams(0, dp(7), questions.size - questionIndex - 1f))
        }
        content.addView(progress, matchParams(dp(7), top = 8))
    }

    private fun addCard(block: LinearLayout.() -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(globalColors.surface, dp(15)).apply {
                setStroke(dp(1), globalColors.border)
            }
            block()
        }
        card.elevation = dp(2).toFloat()
        content.addView(card, matchParams(-2, top = 12))
    }

    private fun LinearLayout.addText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0
    ) {
        val view = TextView(this@QuizActivity).apply {
            text = TextFormat.titleCase(value)
            textSize = GPLTypography.textSize(this@QuizActivity, size)
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
        addView(view, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top)
        })
    }

    private fun addText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0
    ) {
        val view = TextView(this).apply {
            text = TextFormat.titleCase(value)
            textSize = GPLTypography.textSize(this@QuizActivity, size)
            setTextColor(color)
                        setLineSpacing(dp(3).toFloat(), 1f)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
        content.addView(view, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top)
        })
    }

    private fun makeButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = TextFormat.titleCase(label)
            textSize = GPLTypography.textSize(this@QuizActivity, 15f)
            isAllCaps = false
            setMinHeight(dp(52))
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(globalColors.navy, dp(12))
                elevation = dp(2).toFloat()
            setOnClickListener { action() }
        }

    private fun makeSecondaryButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = TextFormat.titleCase(label)
            textSize = GPLTypography.textSize(this@QuizActivity, 15f)
            isAllCaps = false
            setMinHeight(dp(52))
            setTextColor(globalColors.textPrimary)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(globalColors.surface, dp(12)).apply {
                setStroke(dp(1), globalColors.border)
            }
            elevation = dp(1).toFloat()
                setOnClickListener { action() }
        }

    private fun rounded(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    private fun matchParams(height: Int, top: Int = 0) =
        LinearLayout.LayoutParams(-1, height).apply {
            topMargin = dp(top)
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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
