package com.gopakpak.learn

import android.animation.ValueAnimator
import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import android.view.View
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat

class CocokkanKataActivity : GPLBaseActivity() {

    private data class PairItem(val pakpak: String, val indonesia: String)

    private lateinit var body: LinearLayout
    private lateinit var homeBalanceView: TextView
    private lateinit var rewardedButton: TextView
    private var rewardAdInProgress = false
    private val rewardUiHandler = Handler(Looper.getMainLooper())
    private val rewardUiTick = object : Runnable {
        override fun run() {
            if (::rewardedButton.isInitialized && !rewardAdInProgress) {
                updateRewardButtonState()
            }
        }
    }
    private var level = 1
    private var deck = emptyList<PairItem>()
    private var pakpakOrder = emptyList<Int>()
    private var indonesiaOrder = emptyList<Int>()
    private val matched = mutableSetOf<Int>()
    private var selected: Int? = null
    private var selectedFromPakpak: Boolean? = null
    private var hintedPairIndex: Int? = null
    private var hintHelpButton: Button? = null
    private var autoMatchHelpButton: Button? = null
    private var score = 0
    private var combo = 0
    private var comboBonusScore = 0
    private var mistakes = 0
    private var correctMatches = 0
    private var autoMatchedPairs = 0
    private var hintsUsed = 0
    private var roundNumber = 1
    private lateinit var stopwatchView: TextView
    private var lastTimerWarningSecond = -1L
    private var timerWarningAnimator: ValueAnimator? = null
    private lateinit var scoreValueView: TextView
    private lateinit var comboValueView: TextView

    private val timerHandler = Handler(Looper.getMainLooper())
    private var roundStartMs = 0L
    private var elapsedMs = 0L
    private var timerRunning = false
    private var timerPaused = false
    private var roundFinished = false
    private var roundTimedOut = false

    private var memoryPreview = false
    private var memoryPreviewRunning = false
    private var memoryPreviewPaused = false
    private var previewRemainingMs = 0L
    private var previewStartMs = 0L
    private var previewCountdownView: TextView? = null
    private val previewHandler = Handler(Looper.getMainLooper())

    private val previewTick = object : Runnable {
        override fun run() {
            if (!memoryPreview || !memoryPreviewRunning) return

            val elapsed = (SystemClock.elapsedRealtime() - previewStartMs)
                .coerceAtLeast(0L)
            val remaining = (previewRemainingMs - elapsed).coerceAtLeast(0L)

            previewCountdownView?.text =
                "HAFALKAN PASANGAN  •  ${(remaining + 999L) / 1000L} DETIK"

            if (remaining <= 0L) {
                finishMemoryPreview()
            } else {
                previewHandler.postDelayed(this, 100L)
            }
        }
    }

    private fun challengeType(levelNumber: Int, round: Int): String {
        val types = when (levelNumber) {
            1 -> listOf("Basic", "Basic", "Basic", "Random", "Final")
            2 -> listOf("Basic", "Random", "Basic", "Random", "Final")
            3 -> listOf("Matching", "Random", "Matching", "Accuracy", "Final")
            4 -> listOf("Matching", "Accuracy", "Random", "Consistency", "Final")
            5 -> listOf("Matching", "Accuracy", "Consistency", "Mixed Matching", "Final Challenge")
            6 -> listOf("Combo Basic", "Matching", "Combo", "Random Combo", "Final")
            7 -> listOf("Combo", "Combo", "Accuracy", "Random Combo", "Final")
            8 -> listOf("Combo", "Accuracy", "Combo", "Consistency", "Final")
            9 -> listOf("Combo", "Random Combo", "Consistency", "Combo Master", "Final")
            10 -> listOf("Combo", "Accuracy", "Random Combo", "Combo Master", "Combo Final")
            11 -> listOf("Memory Basic", "Memory", "Matching", "Memory Random", "Memory Final")
            12 -> listOf("Memory", "Memory Random", "Memory Accuracy", "Memory Combo", "Memory Master")
            13 -> listOf("Time Basic", "Matching", "Time", "Accuracy", "Time Final")
            14 -> listOf("Time", "Time Random", "Combo Time", "Accuracy Time", "Time Master")
            15 -> listOf("Memory", "Time", "Memory + Combo", "Time + Accuracy", "Ultimate Final")
            16 -> listOf("Expert I", "Combo", "Memory", "Time", "Expert I Final")
            17 -> listOf("Expert I", "Memory", "Combo", "Time + Accuracy", "Expert I Master")
            18 -> listOf("Expert II", "Memory", "Combo", "Time", "Expert II Final")
            19 -> listOf("Expert II", "Memory + Combo", "Time + Combo", "Expert Accuracy", "Expert II Master")
            20 -> listOf("Master Warm-up", "Memory Master", "Combo Master", "Time Master", "Ultimate Master Expert")
            else -> listOf("Basic", "Basic", "Basic", "Random", "Final")
        }
        return types[(round - 1).coerceIn(0, 4)]
    }

    private fun isTimeChallenge(): Boolean {
        val type = challengeType(level, roundNumber)
        return "Time" in type || type == "Ultimate Master Expert"
    }

    private fun isMemoryChallenge(): Boolean {
        val type = challengeType(level, roundNumber)
        return "Memory" in type || type == "Ultimate Master Expert"
    }

    private fun memoryPreviewDurationMs(): Long {
        val seconds = when (targetPairCount(level)) {
            4 -> 5
            5 -> 6
            6 -> 7
            7 -> 8
            8 -> 9
            else -> 5
        }
        return seconds * 1000L
    }

    private fun startMemoryPreview() {
        previewHandler.removeCallbacks(previewTick)
        memoryPreview = true
        memoryPreviewPaused = false
        memoryPreviewRunning = true
        previewRemainingMs = memoryPreviewDurationMs()
        previewStartMs = SystemClock.elapsedRealtime()

        // Pasangan sejajar selama tahap menghafal.
        pakpakOrder = deck.indices.toList()
        indonesiaOrder = deck.indices.toList()

        showRound()
        previewHandler.post(previewTick)
    }

    private fun pauseMemoryPreview() {
        if (!memoryPreview || !memoryPreviewRunning) return

        val elapsed = (SystemClock.elapsedRealtime() - previewStartMs)
            .coerceAtLeast(0L)
        previewRemainingMs = (previewRemainingMs - elapsed).coerceAtLeast(0L)

        memoryPreviewRunning = false
        memoryPreviewPaused = true
        previewHandler.removeCallbacks(previewTick)
    }

    private fun resumeMemoryPreview() {
        if (!memoryPreview || !memoryPreviewPaused) return

        if (previewRemainingMs <= 0L) {
            finishMemoryPreview()
            return
        }

        memoryPreviewPaused = false
        memoryPreviewRunning = true
        previewStartMs = SystemClock.elapsedRealtime()
        previewHandler.removeCallbacks(previewTick)
        previewHandler.post(previewTick)
    }

    private fun cancelMemoryPreview() {
        previewHandler.removeCallbacks(previewTick)
        memoryPreview = false
        memoryPreviewRunning = false
        memoryPreviewPaused = false
        previewRemainingMs = 0L
        previewCountdownView = null
    }

    private fun finishMemoryPreview() {
        if (!memoryPreview) return

        previewHandler.removeCallbacks(previewTick)
        memoryPreview = false
        memoryPreviewRunning = false
        memoryPreviewPaused = false
        previewRemainingMs = 0L
        previewCountdownView = null

        // Acak kedua kolom setelah waktu menghafal selesai.
        pakpakOrder = deck.indices.shuffled()
        indonesiaOrder = deck.indices.shuffled()

        showRound()
        startTimer()
    }

    private fun timeLimitMs(): Long {
        if (!isTimeChallenge()) return 0L
        val seconds = when (targetPairCount(level)) {
            in 4..5 -> 90
            6 -> 105
            7 -> 120
            8 -> 135
            else -> 90
        }
        return seconds * 1000L
    }

    private val timerTick = object : Runnable {
        override fun run() {
            if (!timerRunning || roundFinished) return

            val activeElapsed = elapsedMs +
                (SystemClock.elapsedRealtime() - roundStartMs).coerceAtLeast(0L)
            val limit = timeLimitMs()

            if (limit > 0L) {
                val remaining = (limit - activeElapsed).coerceAtLeast(0L)
                if (::stopwatchView.isInitialized) {
                    stopwatchView.text = "◷  ${formatTime(remaining)}"
                    updateTimerWarning(remaining)
                }
                if (remaining <= 0L) {
                    elapsedMs = limit
                    timerRunning = false
                    timerHandler.removeCallbacks(this)
                    roundTimedOut = true
                    finishRound()
                    return
                }
            } else {
                if (::stopwatchView.isInitialized) {
                    stopwatchView.text = "◷  ${formatTime(activeElapsed)}"
                    clearTimerWarning()
                }
            }

            timerHandler.postDelayed(this, 250L)
        }
    }

    private fun prefs() = getSharedPreferences("gpl_cocokkan_kata_v1", Context.MODE_PRIVATE)
    private fun updateRewardButtonState() {
        if (!::rewardedButton.isInitialized || rewardAdInProgress) return

        rewardUiHandler.removeCallbacks(rewardUiTick)
        val count = GPLRewardLimitManager.rewardCount(this)
        val remaining = GPLRewardLimitManager.cooldownRemaining(this)

        when {
            count >= GPLRewardLimitManager.DAILY_LIMIT -> {
                rewardedButton.text = "▶ Kuota Iklan Hari Ini Habis"
                rewardedButton.isEnabled = false
            }
            remaining > 0L -> {
                val seconds = (remaining + 999L) / 1000L
                rewardedButton.text = "▶ Tunggu ${seconds} Detik"
                rewardedButton.isEnabled = false
                rewardUiHandler.postDelayed(rewardUiTick, 1000L)
            }
            else -> {
                rewardedButton.text = "▶ Iklan +10 Koin · $count/10"
                rewardedButton.isEnabled = true
            }
        }
    }

    private companion object {
        const val TOTAL_LEVELS = 20
        const val ROUNDS_PER_LEVEL = 5
    }

    private fun unlocked() =
        prefs().getInt("unlocked_level", 1).coerceIn(1, TOTAL_LEVELS)

    private fun baseScore(levelNumber: Int): Int = 100

    private fun hintLimit(): Int = if (level >= 16) 2 else 3

    private fun comboBonus(streak: Int): Int = when (streak) {
        3 -> 30
        5 -> 60
        7 -> 100
        else -> 0
    }

    private fun targetPairCount(levelNumber: Int): Int = when (levelNumber) {
        in 1..5 -> 4
        in 6..10 -> 5
        in 11..15 -> 6
        in 16..19 -> 7
        20 -> 8
        else -> 4
    }

    private fun count(): Int {
        val availableMeanings = CocokkanKataData.pairs
            .map { it.indonesia.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
            .size

        return minOf(targetPairCount(level), availableMeanings)
    }

    private fun roundKey(levelNumber: Int, roundNumber: Int, suffix: String) =
        "${suffix}_level_${levelNumber}_round_${roundNumber}"

    private fun roundCompleted(levelNumber: Int, roundNumber: Int) =
        prefs().getBoolean(roundKey(levelNumber, roundNumber, "completed"), false)

    private fun roundsCompleted(levelNumber: Int) =
        (1..ROUNDS_PER_LEVEL).count { roundCompleted(levelNumber, it) }

    private fun levelCompleted(levelNumber: Int) =
        roundsCompleted(levelNumber) >= ROUNDS_PER_LEVEL

    private fun currentRound(levelNumber: Int = level): Int {
        return (1..ROUNDS_PER_LEVEL)
            .firstOrNull { !roundCompleted(levelNumber, it) }
            ?: 1
    }

    private fun roundBestScore(levelNumber: Int, roundNumber: Int) =
        prefs().getInt(roundKey(levelNumber, roundNumber, "best_score"), 0)

    private fun roundBestStars(levelNumber: Int, roundNumber: Int) =
        prefs().getInt(roundKey(levelNumber, roundNumber, "stars"), 0)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun toDisplayTitleCase(value: String): String {
        val lower = value.lowercase(Locale.ROOT)
        return Regex("\\p{L}[\\p{L}\\p{M}]*").replace(lower) { match ->
            match.value.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
    }

    private fun updateTimerWarning(remainingMs: Long) {
        if (!::stopwatchView.isInitialized) return

        val seconds = (remainingMs + 999L) / 1000L
        if (seconds > 10L) {
            clearTimerWarning()
            return
        }

        if (seconds == lastTimerWarningSecond) return
        lastTimerWarningSecond = seconds

        timerWarningAnimator?.cancel()
        stopwatchView.setTextColor(Color.rgb(220, 76, 76))
        stopwatchView.animate().cancel()
        stopwatchView.scaleX = 1f
        stopwatchView.scaleY = 1f

        timerWarningAnimator = ValueAnimator.ofFloat(1f, 1.12f, 1f).apply {
            duration = 420L
            addUpdateListener { animator ->
                val scale = animator.animatedValue as Float
                stopwatchView.scaleX = scale
                stopwatchView.scaleY = scale
            }
            start()
        }
    }

    private fun clearTimerWarning() {
        timerWarningAnimator?.cancel()
        timerWarningAnimator = null
        lastTimerWarningSecond = -1L

        if (::stopwatchView.isInitialized) {
            stopwatchView.animate().cancel()
            stopwatchView.scaleX = 1f
            stopwatchView.scaleY = 1f
            stopwatchView.setTextColor(globalColors.gold)
        }
    }

    private fun formatTime(milliseconds: Long): String {
        val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
        return String.format(
            Locale.ROOT,
            "%02d:%02d",
            totalSeconds / 60L,
            totalSeconds % 60L
        )
    }

    private fun startTimer() {
        timerHandler.removeCallbacks(timerTick)
        elapsedMs = 0L
        roundStartMs = SystemClock.elapsedRealtime()
        timerRunning = true
        timerPaused = false
        roundFinished = false
        roundTimedOut = false
        lastTimerWarningSecond = -1L

        if (::stopwatchView.isInitialized) {
            clearTimerWarning()
            val limit = timeLimitMs()
            stopwatchView.text = formatTime(if (limit > 0L) limit else 0L)
        }

        timerHandler.post(timerTick)
    }

    private fun stopTimer(): Long {
        cancelMemoryPreview()
        clearTimerWarning()
        if (timerRunning) {
            elapsedMs += (SystemClock.elapsedRealtime() - roundStartMs).coerceAtLeast(0L)
        }
        timerRunning = false
        timerPaused = false
        timerHandler.removeCallbacks(timerTick)
        return elapsedMs
    }

    override fun onResponsiveSizeChanged(
        size: GPLResponsive.WindowSize
    ) {
        super.onResponsiveSizeChanged(size)

        if (!::body.isInitialized) return
        if (deck.isEmpty()) return
        if (!timerRunning && !memoryPreviewRunning && !memoryPreviewPaused) return
        if (matched.size >= deck.size) return
        if (isFinishing || isDestroyed) return

        // Bangun ulang kartu tanpa mereset progres atau timer.
        showRound()
    }

    override fun onPause() {
        pauseMemoryPreview()
        if (timerRunning && !roundFinished) {
            elapsedMs += (
                SystemClock.elapsedRealtime() - roundStartMs
            ).coerceAtLeast(0L)

            timerRunning = false
            timerPaused = true
            timerHandler.removeCallbacks(timerTick)
        }

        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        resumeMemoryPreview()

        if (
            timerPaused &&
            !roundFinished &&
            deck.isNotEmpty() &&
            matched.size < deck.size &&
            !isFinishing &&
            !isDestroyed
        ) {
            roundStartMs = SystemClock.elapsedRealtime()
            timerPaused = false
            timerRunning = true
            timerHandler.removeCallbacks(timerTick)
            timerHandler.post(timerTick)
        }
    }

    override fun onDestroy() {
        timerRunning = false
        timerHandler.removeCallbacks(timerTick)
        rewardUiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(globalColors.background)
        }
        root.addView(
            GPLHeader.create(
                activity = this,
                title = "Cocokkan Kata",
                showCoinBalance = true,
                onCoinClick = { showCoinHistory() },
                onCoinViewCreated = { homeBalanceView = it }
            )
        )

        val scroll = ScrollView(this).apply { isFillViewport = true }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(12))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        GPLAdsManager.preloadFullscreenAds(applicationContext)
        showHome()
    }


    private fun showCoinHistory() {
        val transactions = GPLCoinManager.getTransactions(this, 50)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        content.addView(TextView(this).apply {
            text = "🪙 Saldo: ${GPLCoinManager.getBalance(this@CocokkanKataActivity)} Koin"
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 17f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.gold)
            setPadding(0, dp(4), 0, dp(14))
        })

        if (transactions.isEmpty()) {
            content.addView(TextView(this).apply {
                text = "Belum ada transaksi koin."
                textSize = GPLTypography.textSize(this@CocokkanKataActivity, 14f)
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
                    textSize = GPLTypography.textSize(this@CocokkanKataActivity, 14f)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(globalColors.textPrimary)
                })

                row.addView(TextView(this).apply {
                    val sign = if (positive) "+" else ""
                    text = "$sign${transaction.amount} Koin  •  ${formatter.format(Date(transaction.timestamp))}"
                    textSize = GPLTypography.textSize(this@CocokkanKataActivity, 12f)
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
                    val confirm = android.app.AlertDialog.Builder(this@CocokkanKataActivity)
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
                                if (GPLCoinManager.clearTransactions(this@CocokkanKataActivity)) {
                                    confirm.dismiss()
                                    dialog.dismiss()
                                    showCoinHistory()
                                } else {
                                    android.widget.Toast.makeText(
                                        this@CocokkanKataActivity,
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

    private fun showHome() {
        body.removeAllViews()

        // Header jalur dan progres digabung agar lebih hemat ruang.
        panel {
            text("🧭  JALUR PETUALANGAN", 17f, globalColors.gold, true)
            text(
                "PROGRES LEVEL  ${unlocked()} / $TOTAL_LEVELS",
                12f, globalColors.textSecondary, true, 5
            )

            val progressBar = ProgressBar(
                this@CocokkanKataActivity,
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = TOTAL_LEVELS
                progress = unlocked()
                progressTintList = ColorStateList.valueOf(globalColors.gold)
                progressBackgroundTintList =
                    ColorStateList.valueOf(globalColors.border)
            }

            addView(progressBar, LinearLayout.LayoutParams(-1, dp(7)).apply {
                topMargin = dp(9)
            })

            text(
                "Pilih level yang sudah terbuka untuk melanjutkan perjalanan.",
                12f, globalColors.textSecondary, false, 8
            )
        }


        panel {
            val statsRow = LinearLayout(this@CocokkanKataActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            fun makeStat(title: String, value: String, borderColor: Int): LinearLayout {
                return LinearLayout(this@CocokkanKataActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(9), dp(9), dp(9), dp(9))
                    background = shape(globalColors.surfaceAlt, borderColor)

                    addView(TextView(this@CocokkanKataActivity).apply {
                        text = title
                        textSize = GPLTypography.textSize(
                            this@CocokkanKataActivity, 10f
                        )
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(globalColors.textSecondary)
                        gravity = Gravity.CENTER
                    })

                    addView(TextView(this@CocokkanKataActivity).apply {
                        text = value
                        textSize = GPLTypography.textSize(
                            this@CocokkanKataActivity, 16f
                        )
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(globalColors.gold)
                        gravity = Gravity.CENTER
                        setPadding(0, dp(3), 0, 0)
                    })
                }
            }

            statsRow.addView(
                makeStat(
                    "🏆 REKOR TERBAIK",
                    "${prefs().getInt("best_score", 0)} poin",
                    globalColors.gold
                ),
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    rightMargin = dp(5)
                }
            )

            statsRow.addView(
                makeStat(
                    "✓ SELESAI DIMAINKAN",
                    "${prefs().getInt("games_played", 0)} kali",
                    globalColors.border
                ),
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    leftMargin = dp(5)
                }
            )

            addView(statsRow, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(9)
            })
        }

        // Peta level dengan susunan zig-zag.
        for (n in 1..TOTAL_LEVELS) {
            val open = n <= unlocked()
            val completed = levelCompleted(n)
            val selectedLevel = level == n && open
            val stars = prefs().getInt("total_stars_level_$n", 0).coerceIn(0, 15)
            val rounds = roundsCompleted(n)
            val bestScore = prefs().getInt("best_score_level_$n", 0)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(9), dp(10), dp(9))
                background = shape(
                    if (selectedLevel) globalColors.surfaceAlt
                    else globalColors.surface,
                    if (selectedLevel) globalColors.gold
                    else globalColors.border
                )
                alpha = if (open) 1f else 0.62f
                elevation = dp(if (selectedLevel) 3 else 1).toFloat()
                isClickable = open
                isFocusable = open
                isEnabled = open
            }

            val node = TextView(this).apply {
                text = when {
                    completed -> "★"
                    selectedLevel -> "✓"
                    open -> n.toString()
                    else -> "🔒"
                }
                gravity = Gravity.CENTER
                textSize = GPLTypography.textSize(
                    this@CocokkanKataActivity, 20f
                )
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(
                    when {
                        completed || selectedLevel -> globalColors.navy
                        open -> globalColors.gold
                        else -> globalColors.textSecondary
                    }
                )
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(
                        when {
                            completed || selectedLevel -> globalColors.gold
                            open -> globalColors.surfaceAlt
                            else -> globalColors.surfaceAlt
                        }
                    )
                    setStroke(
                        dp(if (selectedLevel) 3 else 1),
                        if (open) globalColors.gold else globalColors.border
                    )
                }
                isEnabled = open
                isClickable = open
                isFocusable = open
            }

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(3), dp(3), dp(3), dp(3))
                isClickable = open
                isFocusable = open
                isEnabled = open
            }

            info.addView(TextView(this).apply {
                text = when {
                    completed -> "LEVEL $n  •  SELESAI"
                    selectedLevel -> "LEVEL $n  •  DIPILIH"
                    open -> "LEVEL $n  •  TERBUKA"
                    else -> "LEVEL $n  •  TERKUNCI"
                }
                textSize = GPLTypography.textSize(
                    this@CocokkanKataActivity, 13f
                )
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(
                    if (open) globalColors.gold
                    else globalColors.textSecondary
                )
            })

            info.addView(TextView(this).apply {
                text = if (open) {
                    "Ronde $rounds/$ROUNDS_PER_LEVEL   •   ⭐ $stars/15"
                } else {
                    "Selesaikan level sebelumnya"
                }
                textSize = GPLTypography.textSize(
                    this@CocokkanKataActivity, 11f
                )
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(4), 0, 0)
            })

            info.addView(TextView(this).apply {
                text = if (open) "$bestScore poin terbaik"
                else "Belum terbuka"
                textSize = GPLTypography.textSize(
                    this@CocokkanKataActivity, 10f
                )
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(3), 0, 0)
            })

            val infoParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                if (n % 2 == 0) rightMargin = dp(10)
                else leftMargin = dp(10)
            }

            // Posisi node bergantian kiri dan kanan.
            if (n % 2 == 0) {
                row.addView(info, infoParams)
                row.addView(node, LinearLayout.LayoutParams(dp(56), dp(56)))
            } else {
                row.addView(node, LinearLayout.LayoutParams(dp(56), dp(56)))
                row.addView(info, infoParams)
            }

            row.setOnClickListener {
                if (open) {
                    level = n
                    startRound()
                }
            }

            // Pastikan ketukan pada node maupun informasi juga memilih level.
            node.setOnClickListener {
                if (open) row.performClick()
            }
            info.setOnClickListener {
                if (open) row.performClick()
            }

            body.addView(
                row,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(5)
                }
            )

            if (n < TOTAL_LEVELS) {
                body.addView(View(this).apply {
                    setBackgroundColor(
                        if (n < unlocked()) globalColors.gold
                        else globalColors.border
                    )
                    alpha = 0.7f
                }, LinearLayout.LayoutParams(dp(2), dp(9)).apply {
                    leftMargin = if (n % 2 == 0) dp(28) else dp(34)
                })
            }
        }
        button("↻  Reset Ulang Game", false) { confirmReset() }
        button("Kembali ke Pusat Permainan", false) { finish() }
        rewardedButton = TextView(this).apply {
            text = "▶ Iklan +10 Koin"
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 15f)
            setTextColor(globalColors.textPrimary)
            gravity = Gravity.CENTER
            minHeight = dp(48)
            setPadding(dp(16), dp(11), dp(16), dp(11))
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(globalColors.surfaceAlt)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), globalColors.gold)
            }
            elevation = dp(2).toFloat()
            isClickable = true
            isFocusable = true
            setOnClickListener {
            if (rewardAdInProgress) return@setOnClickListener

            if (!GPLRewardLimitManager.canReceiveReward(this@CocokkanKataActivity)) {
                updateRewardButtonState()
                return@setOnClickListener
            }

            rewardAdInProgress = true
            rewardedButton.isEnabled = false
            rewardedButton.text = "Memuat Iklan..."

            GPLAdsManager.showRewarded(
                this@CocokkanKataActivity,
                onRewardEarned = {
                    if (!GPLRewardLimitManager.recordSuccessfulReward(this@CocokkanKataActivity)) {
                        rewardAdInProgress = false
                        updateRewardButtonState()
                        Toast.makeText(this@CocokkanKataActivity, "Batas Reward Harian Atau Jeda Reward Tercapai", Toast.LENGTH_SHORT).show()
                        return@showRewarded
                    }
                    rewardAdInProgress = false

                    val oldBalance = GPLCoinManager.getBalance(this@CocokkanKataActivity)
                    val newBalance = GPLCoinManager.addCoins(
                        this@CocokkanKataActivity, 10, "Rewarded Ads Cocokkan Kata"
                    )
                    updateCoinHelpButtonStates()

                    homeBalanceView.text = "🪙$oldBalance"
                    ValueAnimator.ofInt(oldBalance, newBalance).apply {
                        duration = 1100L
                        addUpdateListener {
                            homeBalanceView.text = "🪙${it.animatedValue as Int}"
                        }
                        start()
                    }

                    body.findViewWithTag<TextView>("gpl_reward_animation")?.let {
                        body.removeView(it)
                    }

                    val rewardView = TextView(this@CocokkanKataActivity).apply {
                        tag = "gpl_reward_animation"
                        text = "+10 Koin! 🪙"
                        textSize = GPLTypography.textSize(this@CocokkanKataActivity, 19f)
                        setTextColor(globalColors.gold)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        alpha = 0f
                        translationY = dp(10).toFloat()
                        scaleX = 0.85f
                        scaleY = 0.85f
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                    }
                    body.addView(rewardView, 1, LinearLayout.LayoutParams(-1, -2).apply {
                        topMargin = dp(4)
                        bottomMargin = dp(4)
                    })

                    rewardView.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(650L)
                        .withEndAction {
                            rewardView.animate()
                                .alpha(0f)
                                .setStartDelay(1200L)
                                .setDuration(650L)
                                .withEndAction {
                                    body.removeView(rewardView)
                                }
                                .start()
                        }
                        .start()

                    updateRewardButtonState()
                },
                onUnavailable = {
                    rewardAdInProgress = false
                    updateRewardButtonState()
                    toast("Iklan belum tersedia atau tidak menghasilkan reward. Coba lagi nanti.")
                }
            )
            }
        }
        body.addView(
            rewardedButton,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            }
        )
        updateRewardButtonState()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("Reset Ulang Game?")
            .setMessage(
                "Semua progres Cocokkan Kata akan dihapus, termasuk level terbuka, skor, bintang, rekor waktu, dan jumlah permainan. Game akan kembali ke Level 1. Progres permainan lain tidak terpengaruh."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Reset") { _, _ ->
                cancelMemoryPreview()
                timerHandler.removeCallbacks(timerTick)
                timerRunning = false
                timerPaused = false
                roundFinished = true
                roundTimedOut = false
                elapsedMs = 0L

                prefs().edit().clear().apply()
                CocokkanKataDeckManager.clearHistory(this@CocokkanKataActivity)

                level = 1
                deck = emptyList()
                matched.clear()
                selected = null
                selectedFromPakpak = null
                hintedPairIndex = null
                score = 0
                combo = 0
                comboBonusScore = 0
                mistakes = 0
                correctMatches = 0
                autoMatchedPairs = 0
                hintsUsed = 0
                roundNumber = 1
                elapsedMs = 0L
                roundStartMs = 0L

                showHome()
                toast("Game berhasil direset. Mulai lagi dari Level 1!")
            }
            .show()
    }

    private fun startRound() {
        cancelMemoryPreview()
        roundNumber = currentRound()

        val selectedPairs = CocokkanKataDeckManager.select(
            context = this,
            source = CocokkanKataData.pairs,
            requestedCount = count()
        )
        val chosen = selectedPairs.map {
            PairItem(it.pakpak.trim(), it.indonesia.trim())
        }

        if (chosen.size < count()) {
            body.removeAllViews()
            text("Data pasangan belum cukup untuk level ini.", 15f, globalColors.error, true)
            button("Kembali", false) { showHome() }
            return
        }

        deck = chosen
        matched.clear()
        selected = null
        selectedFromPakpak = null
        hintedPairIndex = null
        score = 0
        combo = 0
        comboBonusScore = 0
        mistakes = 0
        correctMatches = 0
        autoMatchedPairs = 0
        hintsUsed = 0
        elapsedMs = 0L

        if (isMemoryChallenge()) {
            startMemoryPreview()
        } else {
            pakpakOrder = deck.indices.shuffled()
            indonesiaOrder = deck.indices.shuffled()
            showRound()
            startTimer()
        }
    }

    private fun displayedTimeMs(): Long {
        val activeElapsed = elapsedMs + if (timerRunning) {
            (SystemClock.elapsedRealtime() - roundStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        val limit = timeLimitMs()
        return if (limit > 0L) {
            (limit - activeElapsed).coerceAtLeast(0L)
        } else {
            activeElapsed
        }
    }

    private fun showRound() {
        body.removeAllViews()

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val levelInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        levelInfo.addView(TextView(this).apply {
            text = "LEVEL $level"
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 17f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.gold)
        })

        levelInfo.addView(TextView(this).apply {
            text = "RONDE ${roundsCompleted(level) + 1}  •  ${matched.size}/${deck.size} PASANGAN"
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 11f)
            setTextColor(globalColors.textSecondary)
            setPadding(0, dp(3), 0, 0)
        })

        header.addView(levelInfo, LinearLayout.LayoutParams(0, -2, 1f))

        val timerChip = TextView(this).apply {
            text = "◷  ${formatTime(displayedTimeMs())}"
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(globalColors.gold)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = shape(globalColors.surface, globalColors.gold)
        }
        stopwatchView = timerChip
        header.addView(timerChip)

        body.addView(header, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        })

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = shape(globalColors.surface, globalColors.border)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }

        fun addStat(label: String, value: String, color: Int) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            val valueView = TextView(this).apply {
                text = value
                textSize = GPLTypography.textSize(this@CocokkanKataActivity, 17f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(color)
            }

            if (label == "SKOR") scoreValueView = valueView
            if (label == "COMBO") comboValueView = valueView

            item.addView(valueView)
            item.addView(TextView(this).apply {
                text = label
                textSize = GPLTypography.textSize(this@CocokkanKataActivity, 10f)
                gravity = Gravity.CENTER
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(2), 0, 0)
            })
            stats.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }

        addStat("SKOR", score.toString(), globalColors.gold)
        addStat("COMBO", "×$combo", globalColors.success)
        addStat("COCOK", "${matched.size}/${deck.size}", globalColors.textPrimary)

        body.addView(stats, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        })

        val progress = ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = deck.size
            this.progress = matched.size
            progressTintList = ColorStateList.valueOf(globalColors.gold)
            progressBackgroundTintList = ColorStateList.valueOf(globalColors.border)
            minimumHeight = dp(8)
        }

        body.addView(progress, LinearLayout.LayoutParams(-1, dp(8)).apply {
            bottomMargin = dp(12)
        })

        val instruction = TextView(this).apply {
            text = "${challengeType(level, roundNumber).uppercase(Locale.ROOT)}  •  TEMUKAN PASANGAN KATA"
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(globalColors.textSecondary)
            setPadding(0, 0, 0, dp(9))
        }
        body.addView(instruction)

        if (memoryPreview) {
            previewCountdownView = TextView(this).apply {
                text = "HAFALKAN PASANGAN  •  ${(previewRemainingMs + 999L) / 1000L} DETIK"
                textSize = GPLTypography.textSize(this@CocokkanKataActivity, 13f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(globalColors.gold)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = shape(globalColors.surfaceAlt, globalColors.gold)
            }
            body.addView(previewCountdownView, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            })
        }

        val columns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun addColumnTitle(target: LinearLayout, title: String, subtitle: String) {
            val titleBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(5), dp(10), dp(5), dp(10))
                background = shape(globalColors.surfaceAlt, globalColors.border)
            }
            titleBox.addView(TextView(this).apply {
                text = title
                textSize = GPLTypography.textSize(this@CocokkanKataActivity, 13f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(globalColors.gold)
            })
            titleBox.addView(TextView(this).apply {
                text = subtitle
                textSize = GPLTypography.textSize(this@CocokkanKataActivity, 9f)
                gravity = Gravity.CENTER
                setTextColor(globalColors.textSecondary)
                setPadding(0, dp(2), 0, 0)
            })
            target.addView(titleBox, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            })
        }

        addColumnTitle(left, "PAKPAK", "PILIH KATA")
        addColumnTitle(right, "INDONESIA", "PILIH ARTINYA")

        pakpakOrder.filter { it !in matched }.forEach { i ->
            left.addView(
                card(
                    toDisplayTitleCase(deck[i].pakpak),
                    (selected == i && selectedFromPakpak == true) || hintedPairIndex == i
                ) {
                    selectCard(i, fromPakpak = true)
                },
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(7)
                }
            )
        }

        indonesiaOrder.filter { it !in matched }.forEach { i ->
            right.addView(
                card(
                    toDisplayTitleCase(deck[i].indonesia),
                    (selected == i && selectedFromPakpak == false) ||
                        hintedPairIndex == i
                ) {
                    selectCard(i, fromPakpak = false)
                },
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(7)
                }
            )
        }

        columns.addView(left, LinearLayout.LayoutParams(0, -2, 1f).apply {
            rightMargin = dp(5)
        })
        columns.addView(right, LinearLayout.LayoutParams(0, -2, 1f).apply {
            leftMargin = dp(5)
        })
        body.addView(columns)

        if (matched.isNotEmpty()) {
            panel {
                text("✓  PASANGAN DITEMUKAN", 12f, globalColors.success, true)
                matched.forEach { i ->
                    text(
                        "${toDisplayTitleCase(deck[i].pakpak)}  →  ${toDisplayTitleCase(deck[i].indonesia)}",
                        12f, globalColors.textPrimary, false, 5
                    )
                }
            }
        }

        text(
            "Pilih kartu dari salah satu kolom, lalu pasangannya di kolom seberang.",
            11f, globalColors.textSecondary, false, 10
        )

        // Tombol bantuan ringkas dalam dua kolom.
        val helpRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        hintHelpButton = Button(this).apply {
            text = "💡 Petunjuk\n20 Koin"
            isAllCaps = false
            gravity = Gravity.CENTER
            minHeight = dp(54)
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.textPrimary)
            background = shape(globalColors.surfaceAlt, globalColors.gold)
            elevation = dp(2).toFloat()
            setOnClickListener { usePairHint() }
        }

        autoMatchHelpButton = Button(this).apply {
            text = "⚡ Cocokkan\n30 Koin"
            isAllCaps = false
            gravity = Gravity.CENTER
            minHeight = dp(54)
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(globalColors.textPrimary)
            background = shape(globalColors.surfaceAlt, globalColors.border)
            elevation = dp(2).toFloat()
            setOnClickListener { autoMatchPair() }
        }

        helpRow.addView(
            hintHelpButton,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                rightMargin = dp(5)
            }
        )
        helpRow.addView(
            autoMatchHelpButton,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                leftMargin = dp(5)
            }
        )

        body.addView(helpRow, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
            bottomMargin = dp(4)
        })

        updateCoinHelpButtonStates()

        button("Batalkan Pilihan", false) {
            selected = null
            selectedFromPakpak = null
            showRound()
        }
        button("Keluar dari Arena", false) {
            stopTimer()
            showHome()
        }
    }

    private fun animateGameCounter(
        view: TextView,
        from: Int,
        to: Int,
        prefix: String = "",
        suffix: String = ""
    ) {
        view.animate().cancel()
        view.scaleX = 1f
        view.scaleY = 1f

        ValueAnimator.ofInt(from, to).apply {
            duration = 420L
            addUpdateListener {
                view.text = "$prefix${it.animatedValue as Int}$suffix"
            }
            start()
        }

        view.animate()
            .scaleX(1.22f)
            .scaleY(1.22f)
            .setDuration(130L)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180L)
                    .start()
            }
            .start()
    }

    private fun usePairHint() {
        if (memoryPreview || memoryPreviewPaused) return
        if (hintsUsed >= hintLimit()) {
            toast("Batas petunjuk ronde ini sudah tercapai (${hintLimit()} kali).")
            return
        }
        if (hintedPairIndex != null) {
            toast("Petunjuk sebelumnya masih aktif.")
            return
        }

        val index = deck.indices.firstOrNull { it !in matched } ?: return

        if (!GPLCoinManager.spendCoins(this, 20, "Petunjuk Pasangan Cocokkan Kata")) {
            toast("Koin tidak cukup. Butuh 20 Koin.")
            updateCoinHelpButtonStates()
            return
        }

        selected = null
        selectedFromPakpak = null
        hintedPairIndex = index
        hintsUsed++
        refreshCoinHelpBalance()
        showRound()
        toast("Petunjuk pasangan ditampilkan.")
    }

    private fun autoMatchPair() {
        if (memoryPreview || memoryPreviewPaused) return
        val index = deck.indices.firstOrNull { it !in matched } ?: return

        if (!GPLCoinManager.spendCoins(this, 30, "Cocokkan Otomatis Cocokkan Kata")) {
            toast("Koin tidak cukup. Butuh 30 Koin.")
            updateCoinHelpButtonStates()
            return
        }

        matched.add(index)
        autoMatchedPairs++
        selected = null
        selectedFromPakpak = null
        if (hintedPairIndex == index) hintedPairIndex = null

        refreshCoinHelpBalance()
        toast("Satu pasangan berhasil dicocokkan otomatis.")

        if (matched.size == deck.size) {
            finishRound()
        } else {
            showRound()
        }
    }

    private fun refreshCoinHelpBalance() {
        if (::homeBalanceView.isInitialized) {
            homeBalanceView.text = "🪙${GPLCoinManager.getBalance(this)}"
        }
        updateCoinHelpButtonStates()
    }

    private fun updateCoinHelpButtonStates() {
        val balance = GPLCoinManager.getBalance(this)

        hintHelpButton?.apply {
            isEnabled = balance >= 20 && hintedPairIndex == null && hintsUsed < hintLimit()
            alpha = if (isEnabled) 1f else 0.40f
        }

        autoMatchHelpButton?.apply {
            isEnabled = balance >= 30
            alpha = if (isEnabled) 1f else 0.40f
        }
    }

    private fun reshufflePakpakOrder() {
        if (pakpakOrder.size <= 1) return

        val shuffled = pakpakOrder.shuffled()
        pakpakOrder = if (shuffled == pakpakOrder) {
            shuffled.drop(1) + shuffled.first()
        } else {
            shuffled
        }
    }

    private fun reshuffleIndonesiaOrder() {
        if (indonesiaOrder.size <= 1) return

        val shuffled = indonesiaOrder.shuffled()
        indonesiaOrder = if (shuffled == indonesiaOrder) {
            shuffled.drop(1) + shuffled.first()
        } else {
            shuffled
        }
    }

    private fun selectCard(index: Int, fromPakpak: Boolean) {
        if (memoryPreview || memoryPreviewPaused) return
        if (index in matched) return

        val previousIndex = selected
        val previousSide = selectedFromPakpak

        // Setiap klik mengacak kolom yang berlawanan.
        if (fromPakpak) {
            reshuffleIndonesiaOrder()
        } else {
            reshufflePakpakOrder()
        }

        if (previousIndex == null || previousSide == null ||
            previousSide == fromPakpak
        ) {
            selected = index
            selectedFromPakpak = fromPakpak
            showRound()
            return
        }

        // Indeks pasangan tetap, meskipun posisi kartu berubah.
        choose(index)
    }

    private fun choose(rightIndex: Int) {
        val firstIndex = selected
        if (firstIndex == null || selectedFromPakpak == null) {
            toast("Pilih kartu terlebih dahulu.")
            return
        }

        val oldScore = score
        val oldCombo = combo

        if (firstIndex == rightIndex) {
            matched.add(firstIndex)
            correctMatches++
            if (hintedPairIndex == firstIndex) hintedPairIndex = null

            val nextCombo = combo + 1
            val earnedComboBonus = comboBonus(nextCombo)
            score += baseScore(level) + earnedComboBonus
            comboBonusScore += earnedComboBonus
            combo = nextCombo
            selected = null
            selectedFromPakpak = null

            body.animate().cancel()
            body.scaleX = 1f
            body.scaleY = 1f
            body.animate()
                .scaleX(1.025f)
                .scaleY(1.025f)
                .setDuration(120L)
                .withEndAction {
                    body.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(160L)
                        .start()
                }
                .start()

            toast(
                if (nextCombo >= 3) "🔥 COMBO ×$nextCombo! Pasangan benar!"
                else "✓ BENAR! Pasangan cocok."
            )

            if (matched.size == deck.size) {
                finishRound()
            } else {
                showRound()

                if (::scoreValueView.isInitialized) {
                    animateGameCounter(scoreValueView, oldScore, score)
                }
                if (::comboValueView.isInitialized) {
                    animateGameCounter(comboValueView, oldCombo, combo, prefix = "×")
                }
            }
        } else {
            mistakes++
            combo = 0
            selected = null
            selectedFromPakpak = null

            body.animate().cancel()
            body.translationX = 0f
            body.animate()
                .translationX(dp(8).toFloat())
                .setDuration(55L)
                .withEndAction {
                    body.animate()
                        .translationX(-dp(8).toFloat())
                        .setDuration(85L)
                        .withEndAction {
                            body.animate()
                                .translationX(0f)
                                .setDuration(55L)
                                .start()
                        }
                        .start()
                }
                .start()

            showRound()

            if (::comboValueView.isInitialized) {
                animateGameCounter(comboValueView, oldCombo, 0, prefix = "×")
            }

            toast("✕ BELUM COCOK! Combo terputus. Coba lagi!")
        }
    }

    private fun showTimeoutResult(finalTime: Long) {
        body.removeAllViews()

        panel {
            text("WAKTU HABIS!", 23f, globalColors.error, true, 8)
            text("Ronde belum selesai. Progres level tidak berubah.",
                15f, globalColors.textPrimary, false, 8)
            text("Level $level • Ronde $roundNumber/$ROUNDS_PER_LEVEL",
                14f, globalColors.textSecondary, true, 6)
            text("Pasangan benar: $correctMatches",
                14f, globalColors.textSecondary, false, 4)
            text("Kesalahan: $mistakes",
                14f, globalColors.textSecondary, false, 4)
            text("Bantuan otomatis: $autoMatchedPairs",
                14f, globalColors.textSecondary, false, 4)
            text("Waktu: ${formatTime(finalTime)}",
                14f, globalColors.textSecondary, false, 4)
        }

        button("COBA LAGI", true) {
            startRound()
        }
        button("PILIH LEVEL", false) {
            showHome()
        }
    }

    private fun finishRound() {
        if (roundFinished) return
        roundFinished = true

        val finalTime = stopTimer()

        if (roundTimedOut) {
            showTimeoutResult(finalTime)
            return
        }

        // Akurasi dihitung per pasangan manual, bukan jumlah percobaan.
        // Pasangan auto-match dikecualikan; pasangan yang tidak terjawab
        // tetap masuk penyebut dan otomatis dihitung sebagai salah.
        val manualPairCount = (deck.size - autoMatchedPairs).coerceAtLeast(0)
        val accuracy = if (manualPairCount > 0) {
            (correctMatches * 100 / manualPairCount).coerceIn(0, 100)
        } else {
            0
        }

        val stars = when {
            roundTimedOut -> 0
            accuracy >= 90 -> 3
            accuracy >= 75 -> 2
            else -> 1
        }

        val completedBefore = roundCompleted(level, roundNumber)
        val completedCount = roundsCompleted(level) +
            if (completedBefore) 0 else 1
        val levelIsComplete = completedCount >= ROUNDS_PER_LEVEL

        val previousRoundBest = roundBestScore(level, roundNumber)
        val newRoundBest = maxOf(score, previousRoundBest)

        val previousStars = roundBestStars(level, roundNumber)
        val newRoundStars = maxOf(stars, previousStars)

        val previousAccuracy = prefs().getInt(
            roundKey(level, roundNumber, "accuracy"), 0
        )
        val newBestAccuracy = maxOf(accuracy, previousAccuracy)

        // Simpan statistik pasangan manual pada hasil terbaik ronde.
        // Pasangan yang belum terjawab dihitung sebagai salah.
        val keepCurrentAttempt = accuracy >= previousAccuracy
        val currentIncorrectPairs =
            (manualPairCount - correctMatches).coerceAtLeast(0)

        val savedCorrect = if (keepCurrentAttempt) correctMatches else {
            prefs().getInt(roundKey(level, roundNumber, "correct"), 0)
        }
        val savedMistakes = if (keepCurrentAttempt) currentIncorrectPairs else {
            prefs().getInt(roundKey(level, roundNumber, "mistakes"), 0)
        }

        // Akurasi level dihitung dari seluruh jawaban manual lima ronde.
        val levelCorrect = (1..ROUNDS_PER_LEVEL).sumOf { round ->
            if (round == roundNumber) savedCorrect
            else prefs().getInt(roundKey(level, round, "correct"), 0)
        }
        val levelMistakes = (1..ROUNDS_PER_LEVEL).sumOf { round ->
            if (round == roundNumber) savedMistakes
            else prefs().getInt(roundKey(level, round, "mistakes"), 0)
        }
        val levelAttempts = levelCorrect + levelMistakes
        val levelAccuracy = if (levelAttempts > 0) {
            (levelCorrect * 100 / levelAttempts).coerceIn(0, 100)
        } else {
            0
        }

        val previousRoundTime = prefs().getLong(
            roundKey(level, roundNumber, "best_time"), 0L
        )
        val newRoundBestTime = if (previousRoundTime == 0L) {
            finalTime
        } else {
            minOf(previousRoundTime, finalTime)
        }

        val previousBestTime = prefs().getLong("best_time_level_$level", 0L)
        val newBestTime = if (previousBestTime == 0L) {
            finalTime
        } else {
            minOf(previousBestTime, finalTime)
        }

        val nextLevel = if (levelIsComplete) {
            maxOf(unlocked(), (level + 1).coerceAtMost(TOTAL_LEVELS))
        } else {
            unlocked()
        }

        val levelStars = (1..ROUNDS_PER_LEVEL).sumOf { round ->
            if (round == roundNumber) {
                newRoundStars
            } else {
                roundBestStars(level, round)
            }
        }

        val nextRound = (roundNumber + 1).coerceAtMost(ROUNDS_PER_LEVEL)

        prefs().edit()
            .putBoolean(roundKey(level, roundNumber, "completed"), true)
            .putInt(roundKey(level, roundNumber, "best_score"), newRoundBest)
            .putInt(roundKey(level, roundNumber, "stars"), newRoundStars)
            .putInt(roundKey(level, roundNumber, "accuracy"), newBestAccuracy)
            .putInt(roundKey(level, roundNumber, "correct"), savedCorrect)
            .putInt(roundKey(level, roundNumber, "mistakes"), savedMistakes)
            .putInt("level_correct_$level", levelCorrect)
            .putInt("level_mistakes_$level", levelMistakes)
            .putInt("level_accuracy_$level", levelAccuracy)
            .putLong(roundKey(level, roundNumber, "best_time"), newRoundBestTime)
            .putInt("current_round_level_$level", if (levelIsComplete) {
                ROUNDS_PER_LEVEL
            } else {
                nextRound
            })
            .putInt("best_score", maxOf(score, prefs().getInt("best_score", 0)))
            .putInt(
                "best_score_level_$level",
                maxOf(score, prefs().getInt("best_score_level_$level", 0))
            )
            .putLong("best_time_level_$level", newBestTime)
            .putInt("games_played", prefs().getInt("games_played", 0) + 1)
            .putInt("unlocked_level", nextLevel)
            .putInt("stars_level_$level", levelStars)
            .putInt("total_stars_level_$level", levelStars)
            .apply()

        // Hadiah dasar tidak dipotong oleh penggunaan hint.
        val baseReward = (correctMatches * baseScore(level)) / 100 + stars * 5
        val comboReward = comboBonusScore / 100
        val hintPenaltyPercent = minOf(hintsUsed, hintLimit()) * 20
        val adjustedComboReward =
            comboReward * (100 - hintPenaltyPercent) / 100
        // Bonus waktu maksimal 10% dari hadiah dasar,
        // dihitung proporsional terhadap sisa waktu ronde.
        val timeLimit = timeLimitMs()
        val remainingTime = (timeLimit - finalTime).coerceIn(0L, timeLimit)
        val timeBonus = if (isTimeChallenge() && !roundTimedOut && timeLimit > 0L) {
            (baseReward.toLong() * 10L * remainingTime / timeLimit / 100L).toInt()
        } else {
            0
        }

        val reward = baseReward + adjustedComboReward + timeBonus

        GPLCoinManager.addCoins(
            this, reward, "Hadiah permainan Cocokkan Kata"
        )
        homeBalanceView.text = "🪙${GPLCoinManager.getBalance(this)}"

        body.removeAllViews()
        panel {
            text(
                if (levelIsComplete) "LEVEL SELESAI!" else "RONDE SELESAI!",
                23f, globalColors.gold, true
            )
            text(
                "★".repeat(stars) + "☆".repeat(3 - stars),
                30f, globalColors.gold, true, 8
            )
            text(
                "Level $level • Ronde $roundNumber/$ROUNDS_PER_LEVEL",
                15f, globalColors.textPrimary, true, 6
            )
            text("Skor: $score", 21f, globalColors.textPrimary, true, 8)
            text("Akurasi: $accuracy%", 17f, globalColors.success, true, 6)
            text("Akurasi gabungan level: $levelAccuracy%",
                15f, globalColors.gold, true, 6)
            text("Total benar: $levelCorrect • Salah: $levelMistakes",
                13f, globalColors.textSecondary, false, 4)
            text("Jawaban benar: $correctMatches", 14f, globalColors.textSecondary, false, 4)
            text("Kesalahan: $mistakes", 14f, globalColors.textSecondary, false, 4)
            text("Bantuan otomatis: $autoMatchedPairs", 14f, globalColors.textSecondary, false, 4)
            text("Petunjuk digunakan: $hintsUsed", 14f, globalColors.textSecondary, false, 4)
            text("Waktu: ${formatTime(finalTime)}", 15f, globalColors.textPrimary, true, 6)
            text(
                "Rekor tercepat level: ${formatTime(newBestTime)}",
                13f, globalColors.textSecondary, false, 4
            )
            text("Hadiah dasar: +$baseReward koin", 13f, globalColors.textSecondary, false, 3)
            text("Bonus combo: +$comboReward koin", 13f, globalColors.textSecondary, false, 3)
            if (timeBonus > 0) {
                text("Bonus waktu: +$timeBonus koin", 13f, globalColors.success, true, 3)
            }
            if (hintPenaltyPercent > 0) {
                text(
                    "Penalti bonus combo: -$hintPenaltyPercent%",
                    13f, globalColors.error, false, 3
                )
            }
            text("Koin diperoleh: +$reward", 16f, globalColors.gold, true, 8)
            text(
                "Progres level: $completedCount/$ROUNDS_PER_LEVEL ronde",
                14f, globalColors.textSecondary, true, 6
            )
        }

        // Animasi khusus layar hasil ronde.
        val resultPanel = body.getChildAt(0) as? LinearLayout
        resultPanel?.apply {
            alpha = 0f
            translationY = dp(12).toFloat()
            animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(260L)
                .start()
        }

        resultPanel?.let { result ->
            val starView = result.getChildAt(1) as? TextView
            starView?.let { starsText ->
                if (stars > 0) {
                    starsText.text = "☆☆☆"
                    ValueAnimator.ofInt(0, stars).apply {
                        duration = 720L
                        startDelay = 160L
                        addUpdateListener { animator ->
                            val shown = animator.animatedValue as Int
                            starsText.text =
                                "★".repeat(shown) + "☆".repeat(3 - shown)
                            val scale = if (shown > 0) 1.08f else 1f
                            starsText.scaleX = scale
                            starsText.scaleY = scale
                        }
                        start()
                    }
                }
            }

            for (index in 0 until result.childCount) {
                val child = result.getChildAt(index) as? TextView ?: continue
                if (child.text.toString().startsWith("Koin diperoleh:")) {
                    child.scaleX = 0.94f
                    child.scaleY = 0.94f
                    child.animate()
                        .scaleX(1.06f)
                        .scaleY(1.06f)
                        .setStartDelay(420L)
                        .setDuration(180L)
                        .withEndAction {
                            child.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(160L)
                                .start()
                        }
                        .start()
                    break
                }
            }
        }

        if (levelIsComplete) {
            if (level < TOTAL_LEVELS) {
                button("LANJUT LEVEL ${level + 1}", true) {
                    level++
                    startRound()
                }
            } else {
                button("KEMBALI KE DAFTAR LEVEL", true) {
                    showHome()
                }
            }
        } else {
            button("LANJUT RONDE $nextRound", true) {
                startRound()
            }
        }

        button("Pilih Level", false) { showHome() }

        GPLAdsManager.showInterstitialIfReady(this)
    }

    private fun card(value: String, selected: Boolean, action: () -> Unit) =
        TextView(this).apply {
            text = value
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 13f)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(
                if (selected) globalColors.navy else globalColors.textPrimary
            )
            setPadding(dp(7), dp(10), dp(7), dp(10))
            minHeight = dp(64)
            isSingleLine = false
            setHorizontallyScrolling(false)
            setLineSpacing(dp(2).toFloat(), 1f)
            includeFontPadding = true
            hyphenationFrequency = android.text.Layout.HYPHENATION_FREQUENCY_NORMAL

            background = shape(
                if (selected) globalColors.gold else globalColors.surface,
                if (selected) globalColors.gold else globalColors.border
            )

            elevation = dp(if (selected) 5 else 1).toFloat()
            isClickable = true
            isFocusable = true
            contentDescription = if (selected) {
                "$value, dipilih"
            } else {
                value
            }

            if (selected) {
                scaleX = 1f
                scaleY = 1f
                translationY = dp(2).toFloat()

                post {
                    animate()
                        .scaleX(1.025f)
                        .scaleY(1.025f)
                        .translationY(0f)
                        .setDuration(150L)
                        .start()
                }
            }

            setOnClickListener {
                animate().cancel()
                animate()
                    .scaleX(0.97f)
                    .scaleY(0.97f)
                    .setDuration(65L)
                    .withEndAction {
                        action()
                    }
                    .start()
            }
        }

    private fun panel(content: LinearLayout.() -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = shape(globalColors.surface, globalColors.border)
            content()
        }
        body.addView(box, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(12)
        })
    }

    private fun LinearLayout.text(
        value: String, size: Float, color: Int, bold: Boolean, top: Int = 0
    ) {
        addView(TextView(this@CocokkanKataActivity).apply {
            text = value
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, size)
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setLineSpacing(dp(2).toFloat(), 1f)
        }, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top)
        })
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean, top: Int = 0) =
        body.text(value, size, color, bold, top)

    private fun button(label: String, primary: Boolean, action: () -> Unit): Button {
        val b = Button(this).apply {
            text = label
            isAllCaps = false
            gravity = Gravity.CENTER
            textSize = GPLTypography.textSize(this@CocokkanKataActivity, 14f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (primary) globalColors.navy else globalColors.textPrimary)
            minHeight = dp(50)
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = shape(
                if (primary) globalColors.gold else globalColors.surfaceAlt,
                if (primary) globalColors.gold else globalColors.border
            )
            elevation = dp(if (primary) 3 else 1).toFloat()
            setOnClickListener { action() }
        }
        body.addView(b, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
        })
        return b
    }

    private fun shape(fill: Int, stroke: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
