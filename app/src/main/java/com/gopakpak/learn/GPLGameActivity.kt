package com.gopakpak.learn

import android.os.Bundle
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class GPLGameActivity : GPLBaseActivity() {

    private val navy get() = if (globalColors.isDark) globalColors.gold else globalColors.navy
    private val cream get() = globalColors.background
    private val ink get() = globalColors.textPrimary
    private val gold get() = globalColors.gold

    private lateinit var body: LinearLayout
    private lateinit var coinBalanceView: TextView

    private data class WordTile(
        val id: Int,
        val text: String
    )

    private var deck = emptyList<QuizPair>()
    private var available = mutableListOf<WordTile>()
    private var selected = mutableListOf<WordTile>()

    private var index = 0
    private var score = 0
    private var checked = false
    private var hintedWordId: Int? = null
    private var hintUsedThisQuestion = false
    private var autoPlaceUsedThisQuestion = false
    private var resultRewardGranted = false
    private var rewardAdInProgress = false
    private var hintHelpButton: Button? = null
    private var autoPlaceHelpButton: Button? = null
    private var rewardedButton: Button? = null

    private val totalQuestions = 15

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 0)
            setBackgroundColor(cream)
        }

        root.addView(
            GPLHeader.create(
                activity = this,
                title = "Susun Kata",
                showCoinBalance = true,
                onCoinClick = { showCoinHistory() },
                onCoinViewCreated = { coinBalanceView = it }
            )
        )
        updateCoinBalance()

        val scroll = ScrollView(this).apply {
            setFillViewport(true)
        }

        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(8))
        }

        scroll.addView(body)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)
        startGame()
    }

    override fun onResponsiveSizeChanged(
        size: GPLResponsive.WindowSize
    ) {
        super.onResponsiveSizeChanged(size)

        if (!::body.isInitialized) return
        if (deck.isEmpty() || index !in deck.indices) return
        if (isFinishing || isDestroyed) return

        // Render ulang tanpa mengacak atau menghapus progres jawaban.
        showQuestion(reset = false)
    }

    override fun onResume() {
        super.onResume()
        if (::coinBalanceView.isInitialized) updateCoinBalance()
        updateRewardButtonState()
    }

    private fun updateCoinBalance() {
        coinBalanceView.text = "🪙${GPLCoinManager.getBalance(this)}"
        updateHelpButtonStates()
    }

    private fun startGame() {
        val source = QuizData.pairs
            .filter {
                it.pakpak.isNotBlank() &&
                it.indonesia.isNotBlank() &&
                it.pakpak.trim() != it.indonesia.trim() &&
                it.pakpak.trim().split(Regex("\\s+")).size >= 2
            }
            .distinctBy {
                it.pakpak.trim().lowercase(Locale.ROOT)
            }

        if (source.isEmpty()) {
            showMessage("Belum ada data yang cocok untuk permainan.")
            return
        }

        deck = source.shuffled().take(totalQuestions)
        index = 0
        score = 0
        resultRewardGranted = false
        showQuestion()
    }

    private fun showQuestion(reset: Boolean = true) {
        if (reset) {
            checked = false
            selected.clear()
            hintedWordId = null
            hintUsedThisQuestion = false
            autoPlaceUsedThisQuestion = false

            val words = deck[index].pakpak.trim().split(Regex("\\s+"))
            available = words.mapIndexed { i, word ->
                WordTile(i, word)
            }.toMutableList()

            available.shuffle()

            if (available.map { it.text } == words) {
                available.reverse()
            }
        }

        val pair = deck[index]

        body.removeAllViews()

        addText(
            "SOAL ${index + 1} DARI ${deck.size}",
            14f, navy, true
        )

        addCard {
            addText(
                "Petunjuk Bahasa Indonesia",
                13f, gold, true
            )
            addText(
                pair.indonesia,
                19f, ink, true, 6
            )
        }

        addText(
            "Sentuh kata untuk menyusun kalimat Pakpak:",
            14f, navy, true, 8
        )

        addSectionTitle("JAWABAN KAMU")
        renderSelectedWords()

        addSectionTitle("PILIHAN KATA")
        renderAvailableWords()

        hintHelpButton = makeSecondaryButton("Petunjuk Kata • 20 Koin") {
            useNextWordHint()
        }
        body.addView(hintHelpButton, match(-2, 5))

        autoPlaceHelpButton = makeSecondaryButton("Tempatkan Kata • 30 Koin") {
            autoPlaceNextWord()
        }
        body.addView(autoPlaceHelpButton, match(-2, 5))
        updateHelpButtonStates()

        body.addView(
            makeButton("Periksa Jawaban") {
                checkAnswer()
            },
            match(-2, 8)
        )

        body.addView(
            makeSecondaryButton("Kosongkan Jawaban") {
                if (!checked) {
                    available.addAll(selected)
                    selected.clear()
                    showQuestion()
                }
            },
            match(-2, 6)
        )

        rewardedButton = makeSecondaryButton("▶ Iklan +10 Koin") {
            startRewardedAd()
        }
        body.addView(rewardedButton, match(-2, 6))
        updateRewardButtonState()
    }

    private fun renderSelectedWords() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = shape(globalColors.surface, 14).apply {
                setStroke(dp(1), gold)
            }
        }

        if (selected.isEmpty()) {
            container.addView(TextView(this).apply {
                text = TextFormat.titleCase("Sentuh kata di bawah untuk mulai menyusun")
                textSize = GPLTypography.textSize(this@GPLGameActivity, 13f)
                setTextColor(globalColors.textSecondary)
                setPadding(dp(5), dp(8), dp(5), dp(8))
            })
        } else {
            addWordRows(container, selected) { tile ->
                if (!checked) {
                    selected.remove(tile)
                    available.add(tile)
                    showQuestion(reset = false)
                }
            }
        }

        body.addView(container, match(-2, 8))
    }

    private fun renderAvailableWords() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = shape(globalColors.surface, 14).apply {
                setStroke(dp(1), globalColors.border)
            }
        }

        addWordRows(container, available) { tile ->
            if (!checked) {
                available.remove(tile)
                selected.add(tile)
                if (hintedWordId == tile.id) hintedWordId = null
                updateHelpButtonStates()
                showQuestion(reset = false)
            }
        }

        body.addView(container, match(-2, 8))
    }

    private fun addWordRows(
        parent: LinearLayout,
        words: List<WordTile>,
        action: (WordTile) -> Unit
    ) {
        // Tunggu sampai container memiliki ukuran aktual.
        parent.post {
            if (isFinishing || isDestroyed || !parent.isAttachedToWindow) {
                return@post
            }

            val usableWidth = (
                parent.width -
                    parent.paddingLeft -
                    parent.paddingRight
                ).coerceAtLeast(dp(1))

            var currentRow = newWordRow()
            var usedWidth = 0

            for (tile in words) {
                val button = TextView(this).apply {
                    text = TextFormat.titleCase(tile.text)
                    textSize = GPLTypography.textSize(this@GPLGameActivity, 15f)
                    minHeight = dp(44)
                    setTextColor(navy)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = shape(
                        if (tile.id == hintedWordId) globalColors.gold else cream,
                        10
                    ).apply {
                        setStroke(
                            dp(1),
                            if (tile.id == hintedWordId) gold else globalColors.border
                        )
                    }
                    isClickable = true
                    setOnClickListener { action(tile) }
                }

                button.measure(
                    View.MeasureSpec.makeMeasureSpec(
                        0,
                        View.MeasureSpec.UNSPECIFIED
                    ),
                    View.MeasureSpec.makeMeasureSpec(
                        0,
                        View.MeasureSpec.UNSPECIFIED
                    )
                )

                val buttonWidth = button.measuredWidth + dp(8)

                if (usedWidth + buttonWidth > usableWidth && usedWidth > 0) {
                    parent.addView(
                        currentRow,
                        LinearLayout.LayoutParams(-1, -2)
                    )
                    currentRow = newWordRow()
                    usedWidth = 0
                }

                currentRow.addView(
                    button,
                    LinearLayout.LayoutParams(-2, -2).apply {
                        rightMargin = dp(6)
                        bottomMargin = dp(7)
                    }
                )

                usedWidth += buttonWidth
            }

            if (currentRow.childCount > 0) {
                parent.addView(
                    currentRow,
                    LinearLayout.LayoutParams(-1, -2)
                )
            }
        }
    }

    private fun newWordRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.START
    }

    private fun checkAnswer() {
        if (checked) return

        if (selected.size != deck[index].pakpak.trim()
                .split(Regex("\\s+")).size
        ) {
            showFeedback("Susun semua kata terlebih dahulu.", false)
            return
        }

        val answer = selected.joinToString(" ") { it.text }
        val correct = deck[index].pakpak.trim()

        val isRight = answer.equals(
            correct,
            ignoreCase = true
        )

        checked = true

        if (isRight) score++

        body.removeAllViews()

        addText(
            "SOAL ${index + 1} DARI ${deck.size}",
            14f, navy, true
        )

        addCard {
            addText(
                if (isRight) "Jawaban Benar!" else "Belum Tepat",
                21f,
                if (isRight) navy else globalColors.error,
                true
            )

            addText("Jawaban kamu:", 13f, ink, true, 12)
            addText(answer, 17f, ink, false, 5)

            addText("Jawaban yang benar:", 13f, ink, true, 12)
            addText(correct, 19f, navy, true, 5)

            addText(
                "Arti: ${deck[index].indonesia}",
                14f, ink, false, 12
            )
        }

        body.addView(
            makeButton(
                if (index == deck.lastIndex) "Lihat Hasil"
                else "Soal Berikutnya"
            ) {
                if (index == deck.lastIndex) {
                    showResult()
                } else {
                    index++
                    showQuestion()
                }
            },
            match(-2, 18)
        )
    }

    private fun useNextWordHint() {
        if (checked || hintUsedThisQuestion) return

        val isCorrectPrefix = selected.map { it.id } ==
            selected.indices.toList()

        if (!isCorrectPrefix) {
            Toast.makeText(
                this,
                "Susun kata yang sudah dipilih dengan benar terlebih dahulu.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val nextId = selected.size
        if (available.none { it.id == nextId }) return

        if (!GPLCoinManager.spendCoins(
                this, 20, "Petunjuk Kata - Susun Kata"
            )) {
            updateCoinBalance()
            Toast.makeText(this, "Koin tidak mencukupi.", Toast.LENGTH_SHORT).show()
            return
        }

        hintUsedThisQuestion = true
        hintedWordId = nextId
        updateCoinBalance()
        showQuestion(reset = false)
    }

    private fun autoPlaceNextWord() {
        if (checked || autoPlaceUsedThisQuestion) return

        val isCorrectPrefix = selected.map { it.id } ==
            selected.indices.toList()

        if (!isCorrectPrefix) {
            Toast.makeText(
                this,
                "Perbaiki susunan jawaban terlebih dahulu.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val nextId = selected.size
        val tile = available.firstOrNull { it.id == nextId }
        if (tile == null) return

        if (!GPLCoinManager.spendCoins(
                this, 30, "Tempatkan Kata Otomatis - Susun Kata"
            )) {
            updateCoinBalance()
            Toast.makeText(this, "Koin tidak mencukupi.", Toast.LENGTH_SHORT).show()
            return
        }

        available.remove(tile)
        selected.add(tile)
        hintedWordId = null
        autoPlaceUsedThisQuestion = true
        updateCoinBalance()
        showQuestion(reset = false)
    }

    private fun updateHelpButtonStates() {
        val balance = GPLCoinManager.getBalance(this)

        hintHelpButton?.apply {
            isEnabled = balance >= 20 && !hintUsedThisQuestion
            alpha = if (isEnabled) 1f else 0.40f
        }
        autoPlaceHelpButton?.apply {
            isEnabled = balance >= 30 && !autoPlaceUsedThisQuestion
            alpha = if (isEnabled) 1f else 0.40f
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
                    GPLCoinManager.addCoins(
                        this, 10, "Rewarded Ads Susun Kata"
                    )
                    updateCoinBalance()
                    Toast.makeText(
                        this, "+10 Koin berhasil ditambahkan!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this, "Batas reward atau jeda reward tercapai.",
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
                    "Iklan belum tersedia atau tidak menghasilkan reward.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }



    private fun showFeedback(message: String, right: Boolean) {
        val feedback = TextView(this).apply {
            text = TextFormat.titleCase(message)
            textSize = GPLTypography.textSize(this@GPLGameActivity, 14f)
            setTextColor(
                if (right) navy else globalColors.error
            )
            setPadding(0, dp(10), 0, dp(5))
                setLineSpacing(dp(2).toFloat(), 1f)
        }

        body.addView(feedback, match(-2, 5))
    }

    private fun showResult() {
        body.removeAllViews()

        val percent = score * 100 / deck.size
        saveResult(score)
        val coinReward = score
        if (!resultRewardGranted) {
            if (coinReward > 0) {
                GPLCoinManager.addCoins(
                    this, coinReward, "Hadiah permainan Susun Kata"
                )
            }
            resultRewardGranted = true
        }
        updateCoinBalance()

        addCard {
            addText("Permainan Selesai!", 23f, navy, true)
            addText(
                "Skor $score dari ${deck.size}",
                21f, ink, true, 16
            )
            addText(
                "Nilai $percent / 100",
                20f, gold, true, 10
            )
            addText("Hadiah Koin: +$coinReward", 16f, gold, true, 8)
            addText(
                "Terus berlatih agar semakin mahir berbahasa Pakpak!",
                14f, ink, false, 14
            )
        }

        addCard {
            addText(
                "Rekor Terbaik: ${bestScore()} / 100",
                17f, navy, true
            )
            addText(
                "Total permainan: ${gamesPlayed()}",
                14f, ink, false, 8
            )
        }

        body.addView(
            makeButton("Main Lagi") {
                startGame()
            },
            match(-2, 14)
        )

        body.addView(
            makeSecondaryButton("Kembali") {
                finish()
            },
            match(-2, 9)
        )
    
        GPLAdsManager.showInterstitialIfReady(this)
    }

    private fun saveResult(points: Int) {
        val prefs = gamePrefs()
        val percent = points * 100 / deck.size

        prefs.edit()
            .putInt("best_score", maxOf(percent, bestScore()))
            .putInt("games_played", gamesPlayed() + 1)
            .apply()
    }

    private fun bestScore() =
        gamePrefs().getInt("best_score", 0)

    private fun gamesPlayed() =
        gamePrefs().getInt("games_played", 0)

    private fun gamePrefs() =
        getSharedPreferences("gpl_games_v1", Context.MODE_PRIVATE)

    private fun showMessage(message: String) {
        body.removeAllViews()
        addText(message, 16f, ink)
    }

    private fun addSectionTitle(value: String) {
        addText(value, 13f, navy, true, 8)
    }

    private fun addText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0
    ) {
        body.addView(
            TextView(this).apply {
                text = TextFormat.titleCase(value)
                textSize = GPLTypography.textSize(this@GPLGameActivity, size)
                setTextColor(color)
                            setLineSpacing(dp(2).toFloat(), 1f)
                if (bold) typeface = Typeface.DEFAULT_BOLD
            },
            match(-2, top)
        )
    }

    private fun addCard(block: LinearLayout.() -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), dp(10), dp(11), dp(10))
            background = shape(globalColors.surface, 16).apply {
                setStroke(dp(1), globalColors.border)
            }
            elevation = dp(2).toFloat()
            block()
        }

        body.addView(card, match(-2, 8))
    }

    private fun LinearLayout.addText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0
    ) {
        addView(
            TextView(this@GPLGameActivity).apply {
                text = TextFormat.titleCase(value)
                textSize = GPLTypography.textSize(this@GPLGameActivity, size)
                setTextColor(color)
                            setLineSpacing(dp(3).toFloat(), 1f)
                if (bold) typeface = Typeface.DEFAULT_BOLD
            },
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(top)
            }
        )
    }


    private fun showCoinHistory() {
        val transactions = GPLCoinManager.getTransactions(this, 50)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        content.addView(TextView(this).apply {
            text = "🪙 Saldo: ${GPLCoinManager.getBalance(this@GPLGameActivity)} Koin"
            textSize = 17f * globalFontScale
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.gold)
            setPadding(0, dp(4), 0, dp(14))
        })

        if (transactions.isEmpty()) {
            content.addView(TextView(this).apply {
                text = "Belum ada transaksi koin."
                textSize = 14f * globalFontScale
                setTextColor(globalColors.textPrimary)
                setPadding(0, dp(12), 0, dp(12))
            })
        } else {
            val formatter = java.text.SimpleDateFormat(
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
                    textSize = 14f * globalFontScale
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(globalColors.textPrimary)
                })
                row.addView(TextView(this).apply {
                    val sign = if (positive) "+" else ""
                    text = "$sign${transaction.amount} Koin  •  ${formatter.format(java.util.Date(transaction.timestamp))}"
                    textSize = 12f * globalFontScale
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
                    val confirm = android.app.AlertDialog.Builder(this@GPLGameActivity)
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
                                if (GPLCoinManager.clearTransactions(this@GPLGameActivity)) {
                                    confirm.dismiss()
                                    dialog.dismiss()
                                    showCoinHistory()
                                } else {
                                    android.widget.Toast.makeText(
                                        this@GPLGameActivity,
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

    private fun makeButton(
        label: String,
        action: () -> Unit
    ) = Button(this).apply {
        text = TextFormat.titleCase(label)
        isAllCaps = false
        textSize = GPLTypography.textSize(this@GPLGameActivity, 15f)
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        background = shape(globalColors.navy, 13)
                    elevation = dp(2).toFloat()
                    setPadding(dp(16), dp(10), dp(16), dp(10))
        setOnClickListener { action() }
    }

    private fun makeSecondaryButton(
        label: String,
        action: () -> Unit
    ) = Button(this).apply {
        text = TextFormat.titleCase(label)
        isAllCaps = false
        textSize = GPLTypography.textSize(this@GPLGameActivity, 14f)
        setTextColor(navy)
        background = shape(globalColors.surface, 13).apply {
            setStroke(dp(1), globalColors.border)
                }
                elevation = dp(1).toFloat()
                setPadding(dp(16), dp(10), dp(16), dp(10))
        
        setOnClickListener { action() }
    }

    private fun shape(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun match(height: Int, top: Int = 0) =
        LinearLayout.LayoutParams(-1, height).apply {
            topMargin = dp(top)
        }

    private fun dp(value: Int) =
        (value * resources.displayMetrics.density).toInt()
}
