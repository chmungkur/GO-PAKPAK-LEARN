package com.gopakpak.learn

import android.animation.ValueAnimator
import android.app.AlertDialog
import android.content.SharedPreferences
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date

class SusunKalimatActivity : GPLBaseActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout

    private val handler = Handler(Looper.getMainLooper())
    private var level = 1
    private var questionIndex = 0
    private var score = 0
    private var combo = 0
    private var mistakes = 0
    private var startedAt = 0L
    private var elapsedSeconds = 0L
    private var running = false
    private var deck = listOf<SusunKalimatQuestion>()
    private var currentQuestion: SusunKalimatQuestion? = null
    private var answered = false

    private val questionsPerRound = 4

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            elapsedSeconds = (SystemClock.elapsedRealtime() - startedAt) / 1000
            timerView?.text = "Waktu: ${formatTime(elapsedSeconds)}"
            handler.postDelayed(this, 1000)
        }
    }

    private var timerView: TextView? = null
    private var feedbackView: TextView? = null
    private var coinBalanceView: TextView? = null
    private var hintHelpButton: TextView? = null
    private var eliminateHelpButton: TextView? = null

    private var rewardedButton: TextView? = null
    private var rewardAdInProgress = false
    private var hintUsedThisQuestion = false
    private var eliminateUsedThisQuestion = false
    private val optionViews = linkedMapOf<String, TextView>()

    private val rewardButtonUpdater = object : Runnable {
        override fun run() {
            updateRewardButtonState()
            if (rewardedButton != null) handler.postDelayed(this, 1000L)
        }
    }

    private var progressView: ProgressBar? = null

    override fun onResume() {
        super.onResume()
        refreshCoinBalance()
        updateRewardButtonState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("gpl_susun_kalimat_v1", MODE_PRIVATE)
        showHome()
    }

    private fun showPage(content: LinearLayout) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(globalColors.background)
        }

        root.addView(
            GPLHeader.create(
                activity = this,
                title = "Susun Kalimat",
                showCoinBalance = true,
                onCoinClick = { showCoinHistory() },
                onCoinViewCreated = { coinBalanceView = it }
            )
        )

        val scroll = ScrollView(this).apply {
            setFillViewport(true)
            isVerticalScrollBarEnabled = false
        }

        val contentFrame = FrameLayout(this)
        val maxContentWidth = dp(600)

        contentFrame.addView(
            content,
            FrameLayout.LayoutParams(
                maxContentWidth,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
        )

        scroll.addView(
            contentFrame,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // Sesuaikan lebar konten saat ukuran jendela berubah.
        scroll.addOnLayoutChangeListener {
                _, left, _, right, _, oldLeft, _, oldRight, _ ->
            val availableWidth = (right - left).coerceAtLeast(0)
            if (availableWidth <= 0 ||
                availableWidth == oldRight - oldLeft
            ) return@addOnLayoutChangeListener

            val targetWidth = minOf(maxContentWidth, availableWidth)
            val params = content.layoutParams as FrameLayout.LayoutParams

            if (params.width != targetWidth) {
                params.width = targetWidth
                content.layoutParams = params
            }
        }

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        setContentView(root)
    }


    private fun showCoinHistory() {
        val transactions = GPLCoinManager.getTransactions(this, 50)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        content.addView(TextView(this).apply {
            text = "🪙 Saldo: ${GPLCoinManager.getBalance(this@SusunKalimatActivity)} Koin"
            textSize = GPLTypography.textSize(this@SusunKalimatActivity, 17f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.gold)
            setPadding(0, dp(4), 0, dp(14))
        })

        if (transactions.isEmpty()) {
            content.addView(TextView(this).apply {
                text = "Belum ada transaksi koin."
                textSize = GPLTypography.textSize(this@SusunKalimatActivity, 14f)
                setTextColor(globalColors.textPrimary)
                setPadding(0, dp(12), 0, dp(12))
            })
        } else {
            val formatter = SimpleDateFormat(
                "dd MMM yyyy, HH:mm",
                Locale.getDefault()
            )

            transactions.forEach { transaction ->
                val positive = transaction.amount >= 0
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, dp(9), 0, dp(9))
                }

                row.addView(TextView(this).apply {
                    text = transaction.description.ifBlank { "Transaksi Koin" }
                    textSize = GPLTypography.textSize(this@SusunKalimatActivity, 14f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(globalColors.textPrimary)
                })

                row.addView(TextView(this).apply {
                    val sign = if (positive) "+" else ""
                    text = "$sign${transaction.amount} Koin  •  ${formatter.format(Date(transaction.timestamp))}"
                    textSize = GPLTypography.textSize(this@SusunKalimatActivity, 12f)
                    setTextColor(
                        if (positive) globalColors.success else globalColors.error
                    )
                    setPadding(0, dp(3), 0, 0)
                })

                content.addView(row)
                content.addView(View(this).apply {
                    setBackgroundColor(globalColors.border)
                }, LinearLayout.LayoutParams(-1, dp(1)))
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
                    val confirm = android.app.AlertDialog.Builder(this@SusunKalimatActivity)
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
                                if (GPLCoinManager.clearTransactions(this@SusunKalimatActivity)) {
                                    confirm.dismiss()
                                    dialog.dismiss()
                                    showCoinHistory()
                                } else {
                                    android.widget.Toast.makeText(
                                        this@SusunKalimatActivity,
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

    private fun createContent(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(24))
        }
    }

    private fun updateRewardButtonState() {
        val button = rewardedButton ?: return
        val count = GPLRewardLimitManager.rewardCount(this)
        val remaining = GPLRewardLimitManager.cooldownRemaining(this)

        when {
            rewardAdInProgress -> {
                button.text = "Memuat Iklan…"
                button.isEnabled = false
            }
            count >= GPLRewardLimitManager.DAILY_LIMIT -> {
                button.text = "Batas Harian ($count/10)"
                button.isEnabled = false
            }
            remaining > 0L -> {
                button.text = "Tunggu ${(remaining + 999L) / 1000L} dtk · +10 Koin"
                button.isEnabled = false
            }
            else -> {
                button.text = "▶ Iklan +10 Koin · $count/10"
                button.isEnabled = true
            }
        }
        button.alpha = if (button.isEnabled) 1f else 0.65f
    }

    private fun startRewardedAd() {
        if (rewardAdInProgress) return
        if (!GPLRewardLimitManager.canReceiveReward(this)) {
            updateRewardButtonState()
            return
        }

        rewardAdInProgress = true
        updateRewardButtonState()

        GPLAdsManager.showRewarded(
            this,
            onRewardEarned = {
                rewardAdInProgress = false
                if (GPLRewardLimitManager.recordSuccessfulReward(this)) {
                    val oldBalance = GPLCoinManager.getBalance(this)
                    val newBalance = GPLCoinManager.addCoins(
                        this, 10, "Rewarded Ads Susun Kalimat"
                    )
                    updateHelpButtonStates()
                    ValueAnimator.ofInt(oldBalance, newBalance).apply {
                        duration = 1100L
                        addUpdateListener {
                            coinBalanceView?.text = "🪙${it.animatedValue as Int}"
                        }
                        start()
                    }
                    Toast.makeText(
                        this,
                        "+10 Koin berhasil ditambahkan!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Batas reward atau jeda reward tercapai.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                updateRewardButtonState()
            },
            onUnavailable = {
                rewardAdInProgress = false
                updateRewardButtonState()
                Toast.makeText(
                    this,
                    "Iklan belum tersedia atau tidak menghasilkan reward. Coba lagi nanti.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun refreshCoinBalance() {
        coinBalanceView?.text = "🪙${GPLCoinManager.getBalance(this)}"
        updateHelpButtonStates()
    }

    private fun updateHelpButtonStates() {
        val balance = GPLCoinManager.getBalance(this)

        hintHelpButton?.apply {
            isEnabled = balance >= 20
            alpha = if (isEnabled) 1f else 0.40f
        }
        eliminateHelpButton?.apply {
            isEnabled = balance >= 30
            alpha = if (isEnabled) 1f else 0.40f
        }
    }

    private fun showHome() {
    stopTimer()
    val content = createContent().apply {
        setPadding(dp(10), dp(4), dp(10), dp(7))
    }

    content.addView(
        panel().apply {
            setPadding(dp(13), dp(11), dp(13), dp(11))
            addView(text(
                "Lengkapi Kalimat Bahasa Pakpak",
                19f, globalColors.textPrimary, true
            ))
            addView(text(
                "Baca arti kalimat, lalu pilih kata Pakpak yang tepat.",
                13f, globalColors.textSecondary
            ).apply { setPadding(0, dp(4), 0, 0) })
        }
    )

    val best = prefs.getInt("best_score", 0)
    val played = prefs.getInt("games_played", 0)
    val unlocked = prefs.getInt("unlocked_level", 1).coerceIn(1, 4)

    content.addView(
        panel().apply {
            setPadding(dp(13), dp(10), dp(13), dp(10))
            addView(text("Statistik Permainan", 15f, globalColors.textPrimary, true))
            addView(text(
                "Skor Terbaik: $best  •  Permainan: $played",
                13f, globalColors.textSecondary
            ).apply { setPadding(0, dp(4), 0, 0) })
        }
    )


    content.addView(
        text("Pilih Level", 18f, globalColors.textPrimary, true).apply {
            setPadding(dp(2), dp(5), 0, dp(2))
        }
    )

    content.addView(
        panel().apply {
            setPadding(dp(12), dp(9), dp(12), dp(10))
            (layoutParams as? LinearLayout.LayoutParams)?.bottomMargin = dp(9)

            addView(
                text("PROGRES LEVEL", 11f, globalColors.textSecondary, true)
            )
            addView(
                text("$unlocked dari 4 level terbuka", 13f, globalColors.textPrimary, true)
                    .apply { setPadding(0, dp(3), 0, dp(8)) }
            )

            val progress = LinearLayout(this@SusunKalimatActivity).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            repeat(4) { index ->
                progress.addView(
                    View(this@SusunKalimatActivity).apply {
                        background = shape(
                            if (index < unlocked) globalColors.gold
                            else globalColors.surfaceAlt,
                            globalColors.border,
                            5
                        )
                    },
                    LinearLayout.LayoutParams(0, dp(7), 1f).apply {
                        if (index > 0) marginStart = dp(4)
                    }
                )
            }
            addView(progress)
        }
    )

    val descriptions = listOf(
        "Kalimat Pendek",
        "Kalimat Tiga Kata",
        "Kalimat Lebih Panjang",
        "Latihan Campuran"
    )

    val rows = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    for (rowIndex in 0 until 2) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        for (column in 0 until 2) {
            val number = rowIndex * 2 + column + 1
            val locked = number > unlocked
            val score = prefs.getInt("best_score_level_$number", 0)

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.TOP
                minimumHeight = dp(112)
                setPadding(dp(9), dp(8), dp(9), dp(8))
                background = shape(
                    if (locked) globalColors.surfaceAlt else globalColors.surface,
                    if (locked) globalColors.border else globalColors.gold,
                    15
                )

                val top = LinearLayout(this@SusunKalimatActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                top.addView(
                    text(
                        "LEVEL ${number.toString().padStart(2, '0')}",
                        14f,
                        if (locked) globalColors.textSecondary else globalColors.gold,
                        true
                    ),
                    LinearLayout.LayoutParams(0, dp(27), 1f)
                )

                top.addView(
                    text(
                        if (locked) "TERKUNCI" else "TERBUKA",
                        10f,
                        if (locked) globalColors.textSecondary else globalColors.success,
                        true
                    ).apply {
                        gravity = Gravity.CENTER
                        setPadding(dp(7), dp(4), dp(7), dp(4))
                        background = shape(
                            globalColors.surfaceAlt,
                            globalColors.border,
                            8
                        )
                    }
                )
                addView(top)

                addView(
                    text(
                        descriptions[number - 1],
                        13f,
                        globalColors.textPrimary,
                        true
                    ).apply {
                        setPadding(0, dp(9), 0, dp(8))
                    }
                )

                addView(
                    text(
                        "★  Skor Terbaik: $score",
                        11f,
                        globalColors.textSecondary
                    )
                )

                isEnabled = !locked
                setOnClickListener {
                    if (!locked) startLevel(number)
                }
            }

            row.addView(
                card,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    if (column == 0) marginEnd = dp(6)
                    else marginStart = dp(6)
                    bottomMargin = dp(10)
                }
            )
        }
        rows.addView(row)
    }
    content.addView(rows)

    content.addView(
        actionButton("Reset Ulang Game", false) {
            confirmReset()
        }
    )
    content.addView(
        actionButton("Kembali Ke Pusat Permainan", true) {
            finish()
        }
    )

    rewardedButton = actionButton("▶ Iklan +10 Koin", false) {
        startRewardedAd()
    }
    rewardedButton?.layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { setMargins(0, dp(2), 0, dp(5)) }
    content.addView(rewardedButton)
    handler.removeCallbacks(rewardButtonUpdater)
    updateRewardButtonState()
    handler.postDelayed(rewardButtonUpdater, 1000L)

    showPage(content)
}

    private fun startLevel(selectedLevel: Int) {
        handler.removeCallbacks(rewardButtonUpdater)
        rewardedButton = null
        level = selectedLevel.coerceIn(1, 4)
        questionIndex = 0
        score = 0
        combo = 0
        mistakes = 0
        elapsedSeconds = 0
        answered = false

        val source = SusunKalimatData.questions
        val eligible = when (level) {
            1 -> source.filter { wordCount(it) <= 2 }
            2 -> source.filter { wordCount(it) == 3 }
            3 -> source.filter { wordCount(it) >= 4 }
            else -> source
        }

        val pool = if (eligible.size >= questionsPerRound) eligible else source

        // Rotasi soal: gunakan semua soal sebelum memulai siklus baru.
        val historyKey = "used_questions_level_$level"
        val usedQuestions = prefs.getStringSet(historyKey, emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        val remainingQuestions = pool.filterNot {
            it.sentence in usedQuestions
        }

        if (remainingQuestions.isEmpty()) {
            usedQuestions.clear()
            prefs.edit().remove(historyKey).apply()
        }

        val availableQuestions =
            if (remainingQuestions.isEmpty()) pool else remainingQuestions

        // Ronde terakhir dapat berisi kurang dari empat soal.
        deck = availableQuestions.shuffled().take(questionsPerRound)

        startedAt = SystemClock.elapsedRealtime()
        running = true
        handler.removeCallbacks(timerRunnable)
        handler.post(timerRunnable)

        showQuestion()
    }

    private fun showQuestion() {
        if (questionIndex >= deck.size) {
            finishRound()
            return
        }

        currentQuestion = deck[questionIndex]
        answered = false
        hintUsedThisQuestion = false
        eliminateUsedThisQuestion = false
        optionViews.clear()

        val question = currentQuestion ?: return
        val content = createContent().apply {
            setPadding(dp(8), dp(4), dp(8), dp(6))
        }

        val topPanel = panel().apply {
            setPadding(dp(10), dp(5), dp(10), dp(5))
            (layoutParams as? LinearLayout.LayoutParams)?.bottomMargin = dp(6)
        }
        topPanel.addView(
            text("Level $level", 17f, globalColors.gold, true)
        )
        topPanel.addView(
            text(
                "Soal ${questionIndex + 1} Dari ${deck.size}",
                14f,
                globalColors.textSecondary
            ).apply { setPadding(0, dp(3), 0, dp(5)) }
        )

        progressView = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = deck.size
            progress = questionIndex
            progressTintList = android.content.res.ColorStateList.valueOf(globalColors.gold)
            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(globalColors.border)
        }
        topPanel.addView(
            progressView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(7)
            )
        )

        timerView = text(
            "Waktu: ${formatTime(elapsedSeconds)}",
            14f,
            globalColors.textSecondary,
            true
        ).apply { setPadding(0, dp(6), 0, 0) }
        topPanel.addView(timerView)
        content.addView(topPanel)

        val questionPanel = panel().apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
            (layoutParams as? LinearLayout.LayoutParams)?.bottomMargin = dp(6)
            addView(text("Petunjuk Arti", 13f, globalColors.textSecondary, true))
            addView(
                text(
                    question.meaning,
                    17f,
                    globalColors.textPrimary,
                    true
                ).apply { setPadding(0, dp(3), 0, 0) }
            )
        }

        val sentenceWords = question.sentence.split(Regex("\\s+")).toMutableList()
        val targetIndex = question.blankIndex
        val originalWord = sentenceWords.getOrNull(targetIndex).orEmpty()
        val cleanTarget = cleanWord(originalWord)
        val punctuation = originalWord.removePrefix(cleanTarget)
        sentenceWords[targetIndex] = "_____$punctuation"

        questionPanel.addView(
            text(
                "Lengkapi Kalimat Pakpak",
                13f,
                globalColors.textSecondary,
                true
            ).apply { setPadding(0, dp(6), 0, 0) }
        )
        questionPanel.addView(
            text(
                sentenceWords.joinToString(" "),
                19f,
                globalColors.textPrimary,
                true
            ).apply { setPadding(0, dp(3), 0, 0) }
        )
        content.addView(questionPanel)

        content.addView(
            text(
                "Pilih Kata Yang Tepat",
                16f,
                globalColors.textPrimary,
                true
            ).apply {
                setPadding(dp(2), dp(5), 0, dp(5))
            }
        )


        val optionCount = when (level) {
            1 -> 2
            2 -> 3
            else -> 4
        }

        val allWords = SusunKalimatData.questions
            .flatMap { it.sentence.split(Regex("\\s+")) }
            .map { cleanWord(it) }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }

        val distractors = allWords
            .filter { it.lowercase(Locale.ROOT) != cleanTarget.lowercase(Locale.ROOT) }
            .shuffled()
            .take(optionCount - 1)

        val options = (distractors + cleanTarget).shuffled()

        options.chunked(2).forEach { rowOptions ->
            val optionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            rowOptions.forEachIndexed { index, option ->
                val optionView = actionButton(toDisplayTitleCase(option), false) {
                    chooseAnswer(option, cleanTarget)
                }
                optionViews[option.lowercase(Locale.ROOT)] = optionView

                optionView.layoutParams = if (rowOptions.size == 1) {
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, dp(2), 0, dp(3)) }
                } else {
                    LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        setMargins(
                            if (index == 0) 0 else dp(3),
                            dp(2),
                            if (index == 0) dp(3) else 0,
                            dp(3)
                        )
                    }
                }
                optionRow.addView(optionView)
            }

            content.addView(optionRow)
        }

        content.addView(
            panel().apply {
                setPadding(dp(8), dp(5), dp(8), dp(3))
                (layoutParams as? LinearLayout.LayoutParams)?.bottomMargin = dp(6)
                addView(text("Bantuan Koin", 13f, globalColors.gold, true))

                val aidRow = LinearLayout(this@SusunKalimatActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                }

                val hintButton = actionButton("Petunjuk\n20 Koin" , false) {
                    useAnswerHint(cleanTarget)
                }
                hintHelpButton = hintButton
                hintButton.layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                ).apply { setMargins(0, dp(4), dp(3), dp(3)) }

                val eliminateButton = actionButton("Hapus 2 Pilihan\n30 Koin", false) {
                    removeWrongOptions(cleanTarget)
                }
                eliminateHelpButton = eliminateButton
                eliminateButton.layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                ).apply { setMargins(dp(3), dp(4), 0, dp(3)) }

                aidRow.addView(hintButton)
                aidRow.addView(eliminateButton)
                updateHelpButtonStates()
                addView(aidRow)

            }
        )
        feedbackView = text(
            "Pilih jawaban untuk melengkapi kalimat.",
            13f,
            globalColors.textSecondary
        ).apply {
            setPadding(dp(4), dp(5), dp(4), dp(5))
        }
        content.addView(feedbackView)

        showPage(content)
    }


    private fun useAnswerHint(correct: String) {
        if (hintUsedThisQuestion || answered) return

        if (!GPLCoinManager.spendCoins(this, 20, "Petunjuk Susun Kalimat")) {
            Toast.makeText(this, "Koin tidak cukup.", Toast.LENGTH_SHORT).show()
            return
        }

        hintUsedThisQuestion = true
        feedbackView?.apply {
            text = "Petunjuk: Jawaban dimulai dengan huruf '${correct.firstOrNull()?.uppercaseChar() ?: '?'}'."
            setTextColor(globalColors.gold)
        }
        refreshCoinBalance()
    }

    private fun removeWrongOptions(correct: String) {
        if (eliminateUsedThisQuestion || answered) return

        val wrongOptions = optionViews.filter { (word, view) ->
            !word.equals(correct, ignoreCase = true) &&
                view.visibility == android.view.View.VISIBLE
        }.values

        if (wrongOptions.isEmpty()) {
            Toast.makeText(this, "Tidak ada pilihan salah yang tersisa.", Toast.LENGTH_SHORT).show()
            return
        }

        if (!GPLCoinManager.spendCoins(this, 30, "Hapus Pilihan Susun Kalimat")) {
            Toast.makeText(this, "Koin tidak cukup.", Toast.LENGTH_SHORT).show()
            return
        }

        wrongOptions.take(2).forEach {
            it.visibility = android.view.View.GONE
        }
        eliminateUsedThisQuestion = true
        feedbackView?.apply {
            text = "Pilihan yang salah telah dihapus."
            setTextColor(globalColors.success)
        }
        refreshCoinBalance()
    }

    private fun chooseAnswer(selected: String, correct: String) {
        if (answered) return

        if (selected.equals(correct, ignoreCase = true)) {
            answered = true

            // Catat hanya soal yang sudah dijawab dengan benar.
            currentQuestion?.sentence?.let { sentence ->
                val historyKey = "used_questions_level_$level"
                val usedQuestions = prefs.getStringSet(historyKey, emptySet())
                    ?.toMutableSet() ?: mutableSetOf()

                usedQuestions.add(sentence)

                prefs.edit()
                    .putStringSet(historyKey, usedQuestions.toSet())
                    .apply()
            }

            combo++
            score += 100 + ((combo - 1) * 10)

            feedbackView?.apply {
                text = "Benar! Jawaban: ${toDisplayTitleCase(correct)}"
                setTextColor(globalColors.success)
            }

            handler.postDelayed({
                questionIndex++
                showQuestion()
            }, 550)
        } else {
            mistakes++
            combo = 0

            feedbackView?.apply {
                text = "Belum tepat. Coba pilih kata yang lain."
                setTextColor(globalColors.error)
            }
        }
    }

    private fun finishRound() {
        stopTimer()

        val stars = when {
            mistakes == 0 -> 3
            mistakes <= 2 -> 2
            else -> 1
        }

        val oldBest = prefs.getInt("best_score_level_$level", 0)
        val oldUnlocked = prefs.getInt("unlocked_level", 1)

        prefs.edit()
            .putInt("games_played", prefs.getInt("games_played", 0) + 1)
            .putInt("best_score", maxOf(prefs.getInt("best_score", 0), score))
            .putInt("best_score_level_$level", maxOf(oldBest, score))
            .putInt(
                "stars_level_$level",
                maxOf(prefs.getInt("stars_level_$level", 0), stars)
            )
            .putLong(
                "best_time_level_$level",
                if (prefs.getLong("best_time_level_$level", Long.MAX_VALUE) == Long.MAX_VALUE) {
                    elapsedSeconds
                } else {
                    minOf(
                        prefs.getLong("best_time_level_$level", Long.MAX_VALUE),
                        elapsedSeconds
                    )
                }
            )
            .putInt("unlocked_level", maxOf(oldUnlocked, (level + 1).coerceAtMost(4)))
            .apply()

        showResult(stars)
    }

    private fun showResult(stars: Int) {
        val content = createContent()

        content.addView(
            panel().apply {
                gravity = Gravity.CENTER
                addView(
                    text(
                        "Permainan Selesai",
                        22f,
                        globalColors.textPrimary,
                        true
                    ).apply { gravity = Gravity.CENTER }
                )
                addView(
                    text(
                        "★".repeat(stars) + "☆".repeat(3 - stars),
                        34f,
                        globalColors.gold,
                        true
                    ).apply {
                        gravity = Gravity.CENTER
                        setPadding(0, dp(12), 0, dp(12))
                    }
                )
                addView(
                    text(
                        "Skor: $score",
                        19f,
                        globalColors.textPrimary,
                        true
                    ).apply { gravity = Gravity.CENTER }
                )
                addView(
                    text(
                        "Waktu: ${formatTime(elapsedSeconds)}\nKesalahan: $mistakes\nJawaban Benar Beruntun Terbaik: $combo",
                        14f,
                        globalColors.textSecondary
                    ).apply {
                        gravity = Gravity.CENTER
                        setPadding(0, dp(10), 0, 0)
                    }
                )
            }
        )

        if (level < 4) {
            content.addView(
                actionButton("Lanjut Ke Level ${level + 1}", true) {
                    startLevel(level + 1)
                }
            )
        }

        content.addView(
            actionButton("Ulangi Level Ini", false) {
                startLevel(level)
            }
        )
        content.addView(
            actionButton("Pilih Level", false) {
                showHome()
            }
        )

        showPage(content)
        GPLAdsManager.showInterstitialIfReady(this)
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Reset Ulang Game?")
            .setMessage(
                "Semua skor, bintang, waktu terbaik, dan progres Susun Kalimat akan dihapus. Level akan kembali ke Level 1."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Reset") { _, _ ->
                prefs.edit().clear().apply()
                showHome()
                Toast.makeText(
                    this,
                    "Progres Susun Kalimat berhasil direset.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    private fun stopTimer() {
        running = false
        handler.removeCallbacks(timerRunnable)
    }

    private fun wordCount(question: SusunKalimatQuestion): Int {
        return question.sentence.trim().split(Regex("\\s+")).size
    }

    private fun cleanWord(value: String): String {
        return value.trim().trimEnd('.', '?', '!', ',', ';', ':')
    }

    private fun toDisplayTitleCase(value: String): String {
        return value.lowercase(Locale.ROOT).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
        }
    }

    private fun formatTime(seconds: Long): String {
        val minutes = seconds / 60
        val remainder = seconds % 60
        return String.format(Locale.ROOT, "%02d:%02d", minutes, remainder)
    }

    private fun panel(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = shape(
                globalColors.surface,
                globalColors.border,
                16
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            setTextColor(color)
            textSize = GPLTypography.textSize(this@SusunKalimatActivity, size)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            includeFontPadding = true
            setLineSpacing(dp(2).toFloat(), 1f)
        }
    }

    private fun actionButton(
        label: String,
        primary: Boolean,
        action: () -> Unit
    ): TextView {
        return text(
            label,
            15f,
            if (primary) globalColors.background else globalColors.textPrimary,
            true
        ).apply {
            gravity = Gravity.CENTER
            minimumHeight = dp(48)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = shape(
                if (primary) globalColors.gold else globalColors.surfaceAlt,
                if (primary) globalColors.gold else globalColors.border,
                13
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(9)
            }
        }
    }

    private fun shape(
        fill: Int,
        stroke: Int,
        radiusDp: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), stroke)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        stopTimer()
        handler.removeCallbacks(rewardButtonUpdater)
        rewardedButton = null
        super.onDestroy()
    }
}
