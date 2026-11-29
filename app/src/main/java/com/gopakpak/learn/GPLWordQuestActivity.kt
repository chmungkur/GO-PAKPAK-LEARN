package com.gopakpak.learn

import android.app.Dialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class GPLWordQuestActivity : GPLBaseActivity() {

    private enum class Page {
        HOME, WORLDS, LEVELS, ARENA, RESULTS
    }

    private var page = Page.HOME
    private var renderedPage: Page? = null
    private var selectedWorld = QuestWorld.INTRODUCTION
    private var selectedLevel = 1

    private var questRounds: List<QuestRound> = emptyList()
    private var masterRounds: List<QuestMasterRound> = emptyList()
    private val masterLeftSelectedIds = mutableListOf<Int>()
    private val masterRightSelectedIds = mutableListOf<Int>()
    private var masterLeftAnswered = false
    private var masterRightAnswered = false
    private var masterLeftHintUsed = false
    private var masterRightHintUsed = false
    private var masterLeftFeedback = ""
    private var masterRightFeedback = ""
    private var masterLeftHint = ""
    private var masterRightHint = ""
    private var roundIndex = 0
    private val selectedTileIds = mutableListOf<Int>()
    private var roundAnswered = false
    private var hintUsedForRound = false
    private var hintsUsed = 0
    private var wrongAnswers = 0
    private var combo = 0
    private var bestCombo = 0
    private var questScore = 0
    private var feedback = ""
    private var revealedHint = ""

    // State khusus World 5: Master Kata (pilihan ganda).
    private var masterChoiceQuestions: List<QuestMasterChoiceQuestion> = emptyList()
    private var masterChoiceAnswered = false
    private var masterChoiceSelected: String? = null
    private var masterChoiceFeedback = ""
    private var masterChoiceLives = 3
    private var masterChoiceFailed = false
    private var masterChoiceTimeLeft = 15
    private var masterChoiceDeadline = 0L
    private var masterChoiceTimerActive = false
    private var masterChoiceTimerText: TextView? = null
    private var masterChoiceTimerBar: android.widget.ProgressBar? = null
    private val masterChoiceHandler = Handler(Looper.getMainLooper())
    private val masterChoiceTick = object : Runnable {
        override fun run() {
            if (!masterChoiceTimerActive || page != Page.ARENA ||
                selectedWorld != QuestWorld.WORD_MASTER || masterChoiceAnswered
            ) return
            masterChoiceTimeLeft = ((masterChoiceDeadline - SystemClock.elapsedRealtime())
                .coerceAtLeast(0L) / 1000L).toInt()
            masterChoiceTimerText?.text = "${masterChoiceTimeLeft}s"
            masterChoiceTimerBar?.progress = masterChoiceTimeLeft
            if (masterChoiceTimeLeft <= 0) {
                stopMasterChoiceTimer()
                answerMasterChoice(null, timedOut = true)
            } else {
                masterChoiceHandler.postDelayed(this, 200L)
            }
        }
    }

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var arenaControls: LinearLayout

    private lateinit var arenaAnswerText: TextView
    private lateinit var arenaHintCard: LinearLayout
    private lateinit var arenaHintText: TextView
    private lateinit var arenaFeedbackCard: LinearLayout
    private lateinit var arenaFeedbackText: TextView
    private lateinit var arenaScoreValue: TextView
    private lateinit var arenaComboValue: TextView
    private lateinit var arenaHintValue: TextView
    private lateinit var arenaCheckButton: TextView
    private lateinit var arenaNextButton: TextView
    private lateinit var arenaClearButton: TextView
    private lateinit var arenaHintButton: TextView
    private val arenaTileViews = mutableMapOf<Int, TextView>()
    // State khusus arena kolom World 4.
    private val cultureSlotTileIds = mutableListOf<Int?>()
    // Karakter tetap (mis. tanda hubung) tidak membutuhkan tile bank.
    private val cultureSlotFixedChars = mutableListOf<Char?>()
    private val cultureLockedSlots = mutableSetOf<Int>()
    private val cultureSlotWordIndices = mutableListOf<Int>()
    private val cultureSlotViews = mutableListOf<TextView>()
    private val cultureSlotLines = mutableListOf<View>()
    private val cultureBankViews = mutableMapOf<Int, TextView>()
    private var cultureStateRoundIndex = -1


    private val palette get() = globalColors
    private val fontScale get() = globalFontScale

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResponsiveSizeChanged(size: GPLResponsive.WindowSize) {
        if (::root.isInitialized) render()
    }

    override fun onPause() {
        pauseMasterChoiceTimer()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            if (page == Page.ARENA &&
                selectedWorld == QuestWorld.WORD_MASTER &&
                !masterChoiceAnswered && masterChoiceTimeLeft <= 0
            ) {
                answerMasterChoice(null, timedOut = true)
            } else {
                render()
            }
        }
    }

    private fun render() {
        val singleScreenPage =
            (page == Page.ARENA &&
                (selectedLevel != 10 || selectedWorld == QuestWorld.WORD_MASTER) &&
                (selectedWorld != QuestWorld.WORD_MASTER || contentHeightDp >= 680f) ||
                page == Page.RESULTS)

        val previousScrollY =
            if (!singleScreenPage &&
                renderedPage == page &&
                ::scroll.isInitialized
            ) scroll.scrollY else 0

        renderedPage = page

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
        }

        val title = when (page) {
            Page.HOME -> "Pakpak Word Quest"
            Page.WORLDS -> "Peta Petualangan"
            Page.LEVELS -> selectedWorld.title
            Page.ARENA -> if (selectedWorld == QuestWorld.WORD_MASTER)
                "Master Kata" else "Arena Susun Kata"
            Page.RESULTS -> if (selectedWorld == QuestWorld.WORD_MASTER)
                "Hasil Master Kata" else "Petualangan Selesai"
        }

        root.addView(
            GPLHeader.create(
                activity = this,
                title = title,
                darkMode = false,
                fontScale = fontScale,
                onBack = {
                    when (page) {
                        Page.HOME -> finish()
                        Page.WORLDS -> {
                            page = Page.HOME
                            render()
                        }
                        Page.LEVELS -> {
                            page = Page.WORLDS
                            render()
                        }
                        Page.ARENA, Page.RESULTS -> {
                            pauseMasterChoiceTimer()
                            page = Page.LEVELS
                            render()
                        }
                    }
                }
            )
        )

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(12),
                if (singleScreenPage) dp(4) else dp(12),
                dp(12),
                if (singleScreenPage) dp(4) else dp(24)
            )
        }

        if (singleScreenPage) {
            root.addView(
                content,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )
        } else {
            scroll = ScrollView(this).apply {
                isFillViewport = true
                clipToPadding = false
                isVerticalScrollBarEnabled = true
            }

            scroll.addView(content)
            root.addView(
                scroll,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )
        }

        if (page == Page.ARENA) {
            arenaControls = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(3), dp(8), dp(4))
                setBackgroundColor(palette.background)
            }
            root.addView(arenaControls, fullWidth())
        }

        setContentView(root)

        if (!singleScreenPage) {
            scroll.post {
                if (scroll.isAttachedToWindow) {
                    scroll.scrollTo(0, previousScrollY)
                }
            }
        }

        when (page) {
            Page.HOME -> renderHome()
            Page.WORLDS -> renderWorlds()
            Page.LEVELS -> renderLevels()
            Page.ARENA -> renderArena()
            Page.RESULTS -> renderQuestResults()
        }
    }

    private fun renderHome() {
        val completed = PakpakWordQuestProgress.totalCompletedLevels(this)
        val stars = PakpakWordQuestProgress.totalStars(this)
        val balance = GPLCoinManager.getBalance(this)

        val hero = card(
            Color.rgb(10, 27, 61),
            palette.gold,
            22
        ).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(22))
        }

        addText(
            hero,
            "PETUALANGAN KOSAKATA",
            12,
            palette.gold,
            true,
            Gravity.START
        )

        addText(
            hero,
            "PAKPAK\nWORD QUEST",
            27,
            Color.WHITE,
            true,
            Gravity.START
        )

        addText(
            hero,
            "Susun huruf. Temukan kata. Jelajahi dunia.",
            14,
            Color.rgb(231, 235, 243),
            false,
            Gravity.START
        )

        content.addView(hero, fullWidth())

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        stats.addView(
            statCard("🪙", "KOIN", balance.toString()),
            weightedParams()
        )

        stats.addView(
            statCard("⭐", "BINTANG", stars.toString()),
            weightedParams()
        )

        stats.addView(
            statCard("🏆", "LEVEL", "$completed / 50"),
            weightedParams()
        )

        content.addView(stats, fullWidth())
        sectionTitle("PETUALANGANMU")

        val activeWorld = QuestWorld.entries.firstOrNull { world ->
            PakpakWordQuestProgress.isWorldUnlocked(this, world) &&
                PakpakWordQuestProgress.completedLevels(this, world) <
                world.levelCount
        } ?: QuestWorld.WORD_MASTER

        val worldCompleted =
            PakpakWordQuestProgress.completedLevels(this, activeWorld)

        val progressCard = card(palette.surface, palette.border, 18)

        progressCard.orientation = LinearLayout.VERTICAL
        progressCard.setPadding(dp(16), dp(15), dp(16), dp(15))

        addText(
            progressCard,
            "🌍  DUNIA ${activeWorld.id}",
            12,
            palette.gold,
            true,
            Gravity.START
        )

        addText(
            progressCard,
            activeWorld.title,
            19,
            palette.textPrimary,
            true,
            Gravity.START
        )

        addText(
            progressCard,
            "$worldCompleted dari ${activeWorld.levelCount} level selesai",
            13,
            palette.textSecondary,
            false,
            Gravity.START
        )

        val progressBar = android.widget.ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            progress = (
                PakpakWordQuestProgress.worldProgress(
                    this@GPLWordQuestActivity,
                    activeWorld
                ) * 100
            ).toInt()
        }

        progressCard.addView(
            progressBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(8)
            ).apply {
                topMargin = dp(12)
            }
        )

        content.addView(progressCard, fullWidth())

        val startButton = button(
            "MULAI PETUALANGAN  ›",
            Color.rgb(205, 164, 76),
            Color.rgb(10, 27, 61)
        ) {
            page = Page.WORLDS
            render()
        }

        content.addView(
            startButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(56)
            ).apply {
                topMargin = dp(14)
            }
        )

        sectionTitle("JELAJAHI")

        val explore = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        explore.addView(
            menuCard("🌍", "Dunia", "5 dunia petualangan") {
                page = Page.WORLDS
                render()
            },
            weightedParams()
        )

        explore.addView(
            menuCard("⭐", "Prestasi", "Kumpulkan bintang") {
                Toast.makeText(
                    this,
                    "Halaman prestasi akan dikembangkan.",
                    Toast.LENGTH_SHORT
                ).show()
            },
            weightedParams()
        )

        content.addView(explore, fullWidth())

        val statsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        statsRow.addView(
            menuCard("📊", "Statistik", "Progres belajarmu") {
                Toast.makeText(
                    this,
                    "Statistik petualangan akan dikembangkan.",
                    Toast.LENGTH_SHORT
                ).show()
            },
            weightedParams()
        )

        content.addView(statsRow, fullWidth())
    }

    private fun renderWorlds() {
        addText(
            content,
            "LIMA DUNIA. SATU PETUALANGAN.",
            14,
            palette.textPrimary,
            true,
            Gravity.START
        )

        addText(
            content,
            "Jelajahi perjalanan kosakata Pakpak dari hutan hingga puncak.",
            13,
            palette.textSecondary,
            false,
            Gravity.START
        )

        val map = QuestAdventureMapView(this) { world ->
            if (PakpakWordQuestProgress.isWorldUnlocked(this, world)) {
                selectedWorld = world
                page = Page.LEVELS
                render()
            }
        }

        content.addView(
            map,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1550)
            ).apply {
                topMargin = dp(12)
            }
        )
    }

    private inner class QuestAdventureMapView(
        context: android.content.Context,
        private val onWorldSelected: (QuestWorld) -> Unit
    ) : View(context) {

        private val paint = android.graphics.Paint(
            android.graphics.Paint.ANTI_ALIAS_FLAG
        )

        // Canvas menggunakan koordinat Float; helper ini khusus renderer peta.
        private fun dp(value: Number): Float =
            value.toFloat() * resources.displayMetrics.density

        private val nodePositions = listOf(
            0.30f to 0.10f,
            0.72f to 0.29f,
            0.28f to 0.48f,
            0.72f to 0.68f,
            0.34f to 0.88f
        )

        private var downX = 0f
        private var downY = 0f

        private fun color(hex: String) = Color.parseColor(hex)

        private fun fill(color: Int) {
            paint.color = color
            paint.style = android.graphics.Paint.Style.FILL
        }

        private fun stroke(color: Int, width: Float) {
            paint.color = color
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = width
            paint.strokeCap = android.graphics.Paint.Cap.ROUND
            paint.strokeJoin = android.graphics.Paint.Join.ROUND
        }

        private fun text(
            canvas: Canvas,
            value: String,
            x: Float,
            y: Float,
            size: Float,
            color: Int,
            bold: Boolean = false,
            align: android.graphics.Paint.Align =
                android.graphics.Paint.Align.CENTER
        ) {
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = color
            paint.textSize = size
            paint.textAlign = align
            paint.typeface = if (bold) {
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                Typeface.DEFAULT
            }
            canvas.drawText(value, x, y, paint)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            canvas.drawColor(color("#E8E5CE"))

            // Latar setiap wilayah petualangan.
            val zones = listOf(
                color("#D9E8C9"),
                color("#E9DDBB"),
                color("#C9E4D4"),
                color("#D6DFC8"),
                color("#E6DFC9")
            )

            for (i in zones.indices) {
                val top = h * (i / 5f)
                val bottom = h * ((i + 1) / 5f)

                fill(zones[i])
                canvas.drawRect(0f, top, w, bottom, paint)

                // Tekstur lembut bukit.
                fill(Color.argb(35, 255, 255, 255))
                canvas.drawOval(
                    -w * 0.30f,
                    top + (bottom - top) * 0.15f,
                    w * 0.65f,
                    top + (bottom - top) * 0.72f,
                    paint
                )

                fill(Color.argb(25, 65, 100, 55))
                canvas.drawOval(
                    w * 0.45f,
                    top + (bottom - top) * 0.35f,
                    w * 1.25f,
                    bottom + (bottom - top) * 0.15f,
                    paint
                )
            }

            // Sungai berkelok di area Dunia 3.
            val river = android.graphics.Path().apply {
                moveTo(w * 0.02f, h * 0.42f)
                cubicTo(
                    w * 0.55f, h * 0.43f,
                    w * 0.85f, h * 0.49f,
                    w * 0.12f, h * 0.55f
                )
            }

            stroke(color("#9BCBD4"), dp(22).toFloat())
            canvas.drawPath(river, paint)

            stroke(color("#D9F0E8"), dp(8).toFloat())
            canvas.drawPath(river, paint)

            // Gunung di Dunia 4 dan 5.
            drawMountain(canvas, w * 0.16f, h * 0.68f, w * 0.30f)
            drawMountain(canvas, w * 0.84f, h * 0.73f, w * 0.28f)
            drawMountain(canvas, w * 0.48f, h * 0.84f, w * 0.43f)

            // Hutan dekoratif.
            val trees = listOf(
                0.10f to 0.08f, 0.83f to 0.10f,
                0.12f to 0.18f, 0.90f to 0.21f,
                0.10f to 0.34f, 0.91f to 0.38f,
                0.09f to 0.46f, 0.88f to 0.53f,
                0.13f to 0.61f, 0.91f to 0.62f,
                0.12f to 0.76f, 0.91f to 0.79f,
                0.10f to 0.91f, 0.88f to 0.94f
            )

            trees.forEach { (x, y) ->
                drawTree(canvas, w * x, h * y)
            }

            // Rumah-rumah di Dunia 2.
            drawHouse(canvas, w * 0.14f, h * 0.27f)
            drawHouse(canvas, w * 0.88f, h * 0.32f)
            drawHouse(canvas, w * 0.12f, h * 0.35f)

            // Landmark dunia.
            drawLandmark(canvas, w * 0.50f, h * 0.10f, "🌿")
            drawLandmark(canvas, w * 0.50f, h * 0.29f, "🏡")
            drawLandmark(canvas, w * 0.50f, h * 0.48f, "🌊")
            drawLandmark(canvas, w * 0.50f, h * 0.68f, "🏞️")
            drawLandmark(canvas, w * 0.50f, h * 0.88f, "🏆")

            // Jalur petualangan berkelok.
            val path = android.graphics.Path().apply {
                moveTo(w * 0.30f, h * 0.10f)
                cubicTo(w * 0.30f, h * 0.18f, w * 0.88f, h * 0.20f, w * 0.72f, h * 0.29f)
                cubicTo(w * 0.60f, h * 0.37f, w * 0.10f, h * 0.38f, w * 0.28f, h * 0.48f)
                cubicTo(w * 0.42f, h * 0.57f, w * 0.90f, h * 0.58f, w * 0.72f, h * 0.68f)
                cubicTo(w * 0.58f, h * 0.77f, w * 0.12f, h * 0.79f, w * 0.34f, h * 0.88f)
            }

            stroke(color("#B89A63"), dp(25).toFloat())
            canvas.drawPath(path, paint)

            stroke(color("#FFF2CF"), dp(15).toFloat())
            canvas.drawPath(path, paint)

            // Penanda kecil di jalur.
            for (i in 0..20) {
                val t = i / 20f
                val x = w * (0.30f + 0.20f * kotlin.math.sin(t * 4.8f))
                val y = h * (0.10f + t * 0.78f)

                fill(color("#C7A86A"))
                canvas.drawCircle(x, y, dp(2.2f), paint)
            }

            // Node dunia dengan status progres.
            QuestWorld.entries.forEachIndexed { index, world ->
                val (nx, ny) = nodePositions[index]
                val x = w * nx
                val y = h * ny

                val unlocked =
                    PakpakWordQuestProgress.isWorldUnlocked(context, world)

                val completed =
                    PakpakWordQuestProgress.completedLevels(context, world)

                val allCompleted = completed >= world.levelCount
                val active = unlocked && !allCompleted

                drawWorldNode(
                    canvas,
                    x,
                    y,
                    world,
                    unlocked,
                    allCompleted,
                    completed
                )
            }
        }

        private fun drawMountain(
            canvas: Canvas,
            x: Float,
            y: Float,
            size: Float
        ) {
            val path = android.graphics.Path().apply {
                moveTo(x - size * 0.50f, y + size * 0.42f)
                lineTo(x - size * 0.12f, y - size * 0.48f)
                lineTo(x + size * 0.12f, y - size * 0.12f)
                lineTo(x + size * 0.30f, y - size * 0.38f)
                lineTo(x + size * 0.55f, y + size * 0.42f)
                close()
            }

            fill(color("#9DAF91"))
            canvas.drawPath(path, paint)

            val snow = android.graphics.Path().apply {
                moveTo(x - size * 0.12f, y - size * 0.48f)
                lineTo(x + size * 0.05f, y - size * 0.20f)
                lineTo(x - size * 0.04f, y - size * 0.13f)
                lineTo(x - size * 0.18f, y - size * 0.18f)
                close()
            }

            fill(color("#F5F0DE"))
            canvas.drawPath(snow, paint)
        }

        private fun drawTree(canvas: Canvas, x: Float, y: Float) {
            fill(color("#92734C"))
            canvas.drawRoundRect(
                x - dp(3f), y, x + dp(3f), y + dp(15f),
                dp(3f), dp(3f), paint
            )

            fill(color("#557C52"))
            canvas.drawCircle(x, y - dp(5f), dp(12f), paint)

            fill(color("#6E9560"))
            canvas.drawCircle(x - dp(5f), y - dp(9f), dp(8f), paint)

            fill(color("#87A873"))
            canvas.drawCircle(x + dp(5f), y - dp(10f), dp(7f), paint)
        }

        private fun drawHouse(canvas: Canvas, x: Float, y: Float) {
            fill(color("#E9C98B"))
            canvas.drawRect(
                x - dp(14f), y,
                x + dp(14f), y + dp(18f), paint
            )

            val roof = android.graphics.Path().apply {
                moveTo(x - dp(19f), y)
                lineTo(x, y - dp(15f))
                lineTo(x + dp(19f), y)
                close()
            }

            fill(color("#8A5841"))
            canvas.drawPath(roof, paint)

            fill(color("#6B4936"))
            canvas.drawRect(
                x - dp(4f), y + dp(8f),
                x + dp(4f), y + dp(18f), paint
            )
        }

        private fun drawLandmark(
            canvas: Canvas,
            x: Float,
            y: Float,
            emoji: String
        ) {
            fill(Color.argb(50, 60, 70, 40))
            canvas.drawOval(
                x - dp(27f), y + dp(20f),
                x + dp(27f), y + dp(31f),
                paint
            )

            text(
                canvas,
                emoji,
                x,
                y + dp(20f),
                dp(39f).toFloat(),
                Color.WHITE
            )
        }

        private fun drawWorldNode(
            canvas: Canvas,
            x: Float,
            y: Float,
            world: QuestWorld,
            unlocked: Boolean,
            completed: Boolean,
            levelCompleted: Int
        ) {
            val radius = dp(34f).toFloat()

            // Bayangan node.
            fill(Color.argb(45, 30, 30, 20))
            canvas.drawCircle(x, y + dp(5f), radius + dp(3f), paint)

            // Lingkaran luar.
            fill(
                if (completed) color("#D5AC4B")
                else if (unlocked) color("#F5D98B")
                else color("#B7B7AD")
            )
            canvas.drawCircle(x, y, radius + dp(4f), paint)

            // Lingkaran utama.
            fill(
                if (completed) color("#FFF0C5")
                else if (unlocked) color("#FFF8E7")
                else color("#D5D5CD")
            )
            canvas.drawCircle(x, y, radius, paint)

            stroke(
                if (unlocked) color("#B58A36") else color("#9A9A91"),
                dp(2f).toFloat()
            )
            canvas.drawCircle(x, y, radius, paint)

            val icon = when (world) {
                QuestWorld.INTRODUCTION -> "🌿"
                QuestWorld.DAILY_LIFE -> "🏡"
                QuestWorld.NATURE_ANIMALS -> "🐾"
                QuestWorld.PAKPAK_CULTURE -> "🏞️"
                QuestWorld.WORD_MASTER -> "👑"
            }

            text(
                canvas,
                if (!unlocked) "🔒" else icon,
                x,
                y + dp(10f),
                dp(30f).toFloat(),
                palette.textPrimary
            )

            // Nomor dunia.
            fill(if (unlocked) color("#17345D") else color("#77776F"))
            canvas.drawCircle(
                x - radius * 0.68f,
                y - radius * 0.65f,
                dp(13f),
                paint
            )

            text(
                canvas,
                world.id.toString(),
                x - radius * 0.68f,
                y - radius * 0.65f + dp(5f),
                dp(13f).toFloat(),
                Color.WHITE,
                true
            )

            // Label.
            val labelWidth = wSafe() * 0.78f
            val labelHeight = dp(54f).toFloat()
            val labelY = y + radius + dp(9f)

            val rect = android.graphics.RectF(
                x - labelWidth / 2,
                labelY,
                x + labelWidth / 2,
                labelY + labelHeight
            )

            fill(Color.argb(if (unlocked) 230 else 170, 255, 250, 235))
            canvas.drawRoundRect(
                rect,
                dp(14f),
                dp(14f),
                paint
            )

            text(
                canvas,
                world.title,
                x,
                labelY + dp(21f),
                dp(13f).toFloat(),
                color("#17345D"),
                true
            )

            text(
                canvas,
                when {
                    completed -> "🏆 SELESAI"
                    unlocked -> "$levelCompleted / ${world.levelCount} LEVEL"
                    else -> "DUNIA TERKUNCI"
                },
                x,
                labelY + dp(41f),
                dp(10f).toFloat(),
                if (unlocked) color("#967027") else color("#77776F"),
                true
            )
        }

        private fun wSafe(): Float = width.toFloat().coerceAtLeast(dp(1f))

        override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    return true
                }

                android.view.MotionEvent.ACTION_UP -> {
                    val dx = event.x - downX
                    val dy = event.y - downY

                    if (kotlin.math.abs(dx) < dp(12f) &&
                        kotlin.math.abs(dy) < dp(12f)
                    ) {
                        val w = width.toFloat()

                        nodePositions.forEachIndexed { index, (nx, ny) ->
                            val x = w * nx
                            val y = height * ny

                            if (kotlin.math.hypot(
                                    (event.x - x).toDouble(),
                                    (event.y - y).toDouble()
                                ) < dp(65f)
                            ) {
                                performClick()
                                onWorldSelected(QuestWorld.entries[index])
                                return true
                            }
                        }
                    }

                    return true
                }

                android.view.MotionEvent.ACTION_CANCEL -> return true
            }

            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }

    private fun renderLevels() {
        val completed =
            PakpakWordQuestProgress.completedLevels(this, selectedWorld)

        addText(
            content,
            selectedWorld.description,
            14,
            palette.textSecondary,
            false,
            Gravity.START
        )

        addText(
            content,
            "$completed / ${selectedWorld.levelCount} level selesai",
            13,
            palette.gold,
            true,
            Gravity.START
        )

        val columns = if (contentWidthDp >= 600f) 4 else 2
        val rows = selectedWorld.levelCount / columns +
            if (selectedWorld.levelCount % columns != 0) 1 else 0

        var level = 1

        repeat(rows) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            repeat(columns) {
                if (level <= selectedWorld.levelCount) {
                    val currentLevel = level

                    val progress =
                        PakpakWordQuestProgress.getLevelProgress(
                            this,
                            selectedWorld,
                            currentLevel
                        )

                    val tile = card(
                        if (progress.completed) {
                            Color.rgb(255, 248, 225)
                        } else if (progress.unlocked) {
                            palette.surface
                        } else {
                            palette.surfaceAlt
                        },
                        if (progress.completed) palette.gold else palette.border,
                        16
                    )

                    tile.orientation = LinearLayout.VERTICAL
                    tile.gravity = Gravity.CENTER
                    tile.setPadding(dp(8), dp(12), dp(8), dp(12))

                    addText(
                        tile,
                        if (!progress.unlocked) "🔒"
                        else if (progress.completed) "🏅"
                        else "⚪",
                        19,
                        palette.gold,
                        true,
                        Gravity.CENTER
                    )

                    addText(
                        tile,
                        "LEVEL $currentLevel",
                        14,
                        palette.textPrimary,
                        true,
                        Gravity.CENTER
                    )

                    addText(
                        tile,
                        if (progress.completed) {
                            "★".repeat(progress.bestStars) +
                                "☆".repeat(3 - progress.bestStars)
                        } else if (progress.unlocked) {
                            "MULAI"
                        } else {
                            "TERKUNCI"
                        },
                        12,
                        if (progress.completed) palette.gold
                        else palette.textSecondary,
                        true,
                        Gravity.CENTER
                    )

                    if (progress.unlocked) {
                        tile.setOnClickListener {
                            startQuestLevel(currentLevel)
                        }
                    }

                    row.addView(
                        tile,
                        LinearLayout.LayoutParams(0, -2, 1f).apply {
                            setMargins(dp(4), dp(4), dp(4), dp(4))
                        }
                    )

                    level++
                } else {
                    row.addView(View(this), weightedParams())
                }
            }

            content.addView(row, fullWidth())
        }
    }


    private fun startQuestLevel(level: Int) {
        selectedLevel = level
        if (selectedWorld == QuestWorld.WORD_MASTER) {
            masterRounds = emptyList()
            questRounds = emptyList()
            masterChoiceQuestions = try {
                PakpakWordQuestEngine.createMasterChoiceSession(
                    context = this,
                    level = level,
                    roundCount = 5
                )
            } catch (error: Exception) {
                Toast.makeText(
                    this,
                    error.message ?: "Data Master Kata belum mencukupi.",
                    Toast.LENGTH_LONG
                ).show()
                page = Page.LEVELS
                render()
                return
            }
            roundIndex = 0
            masterChoiceAnswered = false
            masterChoiceSelected = null
            masterChoiceFeedback = ""
            masterChoiceLives = 3
            masterChoiceFailed = false
            masterChoiceTimeLeft = masterChoiceDuration(level)
            masterChoiceTimerActive = false
            stopMasterChoiceTimer()
            selectedTileIds.clear()
            hintsUsed = 0
            wrongAnswers = 0
            combo = 0
            bestCombo = 0
            questScore = 0
            feedback = ""
            revealedHint = ""
            page = Page.ARENA
            render()
            return
        }
        masterRounds = if (level == 10) {
            PakpakWordQuestEngine.createMasterPairs(roundCount = 5)
        } else {
            emptyList()
        }
        questRounds = if (level == 10) {
            masterRounds.map { it.left }
        } else {
            PakpakWordQuestEngine.createWorldLevelSession(
                context = this,
                level = level,
                world = selectedWorld,
                roundCount = 5
            )
        }

        roundIndex = 0
        selectedTileIds.clear()

        // Pastikan slot dan petunjuk level sebelumnya tidak terbawa.
        cultureStateRoundIndex = -1
        cultureSlotTileIds.clear()
        cultureSlotFixedChars.clear()
        cultureLockedSlots.clear()
        cultureSlotWordIndices.clear()

        masterLeftSelectedIds.clear()
        masterRightSelectedIds.clear()
        masterLeftAnswered = false
        masterRightAnswered = false
        masterLeftHintUsed = false
        masterRightHintUsed = false
        masterLeftFeedback = ""
        masterRightFeedback = ""
        masterLeftHint = ""
        masterRightHint = ""
        roundAnswered = false
        hintUsedForRound = false
        hintsUsed = 0
        wrongAnswers = 0
        combo = 0
        bestCombo = 0
        questScore = 0
        feedback = ""
        revealedHint = ""

        page = Page.ARENA
        render()
    }

    private fun renderArena() {
        if (selectedWorld == QuestWorld.WORD_MASTER) {
            renderMasterChoiceArena()
            return
        }
        if (selectedLevel == 10) {
            renderMasterArena()
            return
        }

        if (questRounds.isEmpty() || roundIndex !in questRounds.indices) {
            page = Page.LEVELS
            render()
            return
        }

        val round = questRounds[roundIndex]
        if (selectedWorld == QuestWorld.PAKPAK_CULTURE) {
            renderCultureArena(round)
            return
        }

        arenaTileViews.clear()
        arenaControls.removeAllViews()

        addText(
            content,
            "${selectedWorld.title}  •  LEVEL $selectedLevel",
            12, palette.gold, true, Gravity.START
        )

        addText(
            content,
            "SOAL ${roundIndex + 1} DARI ${questRounds.size}",
            14, palette.textPrimary, true, Gravity.START
        )

        val progressTrack = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(palette.surfaceAlt, 8)
        }

        progressTrack.addView(
            View(this).apply { setBackgroundColor(palette.gold) },
            LinearLayout.LayoutParams(0, dp(7), (roundIndex + 1).toFloat())
        )
        progressTrack.addView(
            View(this),
            LinearLayout.LayoutParams(
                0, dp(7),
                (questRounds.size - roundIndex - 1).coerceAtLeast(0).toFloat()
            )
        )
        content.addView(
            progressTrack,
            fullWidth().apply { setMargins(0, dp(4), 0, dp(6)) }
        )

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val scoreCard = statCard("⭐", "SKOR", questScore.toString())
        val comboCard = statCard("🔥", "COMBO", combo.toString())
        val hintCard = statCard("💡", "PETUNJUK", "$hintsUsed/2")

        arenaScoreValue = scoreCard.getChildAt(2) as TextView
        arenaComboValue = comboCard.getChildAt(2) as TextView
        arenaHintValue = hintCard.getChildAt(2) as TextView

        listOf(scoreCard, comboCard, hintCard).forEach { item ->
            stats.addView(
                item,
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
            )
        }
        content.addView(stats, fullWidth())

        val questionCard = card(
            Color.rgb(10, 27, 61), palette.gold, 20
        ).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }

        addText(
            questionCard, round.questionLabel,
            12, palette.gold, true, Gravity.CENTER
        )
        addText(
            questionCard, round.promptText,
            23, Color.WHITE, true, Gravity.CENTER
        )
        content.addView(
            questionCard,
            fullWidth().apply { setMargins(0, dp(6), 0, dp(6)) }
        )

        addText(
            content, "SENTUH HURUF UNTUK MENYUSUN JAWABAN",
            11, palette.textSecondary, true, Gravity.CENTER
        )

        val answerCard = card(palette.surface, palette.gold, 14).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(7), dp(8), dp(7))
        }

        arenaAnswerText = addText(
            answerCard, "Pilih huruf di bawah",
            22, palette.textPrimary, true, Gravity.CENTER
        )
        content.addView(
            answerCard,
            fullWidth().apply { setMargins(0, dp(4), 0, dp(5)) }
        )

        // Grid huruf: ukuran kotak seragam dan setiap baris terpusat.
        val columns = ((contentWidthDp - 16f) / 50f)
            .toInt()
            .coerceIn(3, 8)

        val tileSizeDp = (
            (contentWidthDp - 16f - columns * 6f) / columns
        ).toInt().coerceIn(44, 56)

        round.tiles.chunked(columns).forEach { tileRow ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            tileRow.forEach { tile ->
                val tileButton = button(
                    tile.letter.uppercaseChar().toString(),
                    palette.surfaceAlt,
                    palette.textPrimary
                ) {
                    if (!roundAnswered) {
                        if (selectedTileIds.contains(tile.id)) {
                            selectedTileIds.remove(tile.id)
                        } else {
                            selectedTileIds.add(tile.id)
                        }
                        feedback = "Susunan diperbarui. Periksa jawabanmu."
                        updateArenaUi(round)
                    }
                }

                tileButton.textSize = 18f * fontScale
                tileButton.gravity = Gravity.CENTER
                tileButton.setPadding(0, 0, 0, 0)
                tileButton.minWidth = 0
                tileButton.minHeight = dp(tileSizeDp)
                arenaTileViews[tile.id] = tileButton

                row.addView(
                    tileButton,
                    LinearLayout.LayoutParams(
                        dp(tileSizeDp),
                        dp(tileSizeDp)
                    ).apply {
                        setMargins(dp(3), dp(3), dp(3), dp(3))
                    }
                )
            }

            content.addView(row, fullWidth())
        }

        // Kartu petunjuk tetap berada di panel bawah.
        arenaHintCard = card(palette.surfaceAlt, palette.gold, 14).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        arenaHintText = addText(
            arenaHintCard, "",
            13, palette.gold, true, Gravity.START
        )
        arenaControls.addView(
            arenaHintCard,
            fullWidth().apply { setMargins(0, dp(2), 0, dp(3)) }
        )

        // Feedback selalu terlihat, termasuk setelah jawaban salah.
        arenaFeedbackCard = card(palette.surface, palette.border, 14).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        arenaFeedbackText = addText(
            arenaFeedbackCard,
            "Susun huruf, lalu tekan PERIKSA JAWABAN.",
            13, palette.textPrimary, true, Gravity.CENTER
        )
        arenaControls.addView(
            arenaFeedbackCard,
            fullWidth().apply { setMargins(0, dp(1), 0, dp(3)) }
        )

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        arenaClearButton = button(
            "HAPUS", palette.surfaceAlt, palette.textPrimary
        ) {
            selectedTileIds.clear()
            feedback = "Jawaban dikosongkan. Silakan susun kembali."
            updateArenaUi(round)
        }

        arenaHintButton = button(
            "PETUNJUK", palette.surfaceAlt, palette.gold
        ) {
            if (!hintUsedForRound && hintsUsed < 2) {
                hintUsedForRound = true
                hintsUsed++
                questScore = (questScore - 25).coerceAtLeast(0)
                revealedHint =
                    "Huruf pertama kata ini adalah " +
                    round.answerText.first().uppercaseChar() + "."
                feedback = "Petunjuk digunakan. Coba susun kata tersebut."
                updateArenaUi(round)
            } else {
                Toast.makeText(
                    this,
                    "Petunjuk maksimal 2 kali per level dan 1 kali per soal.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        actions.addView(
            arenaClearButton,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
        )
        actions.addView(
            arenaHintButton,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
        )
        arenaControls.addView(actions, fullWidth())

        arenaCheckButton = button(
            "PERIKSA JAWABAN", palette.gold, Color.WHITE
        ) {
            val currentAnswer = PakpakWordQuestEngine.buildAnswer(
                round.tiles, selectedTileIds
            )

            if (currentAnswer.isBlank()) {
                feedback = "Pilih huruf terlebih dahulu sebelum memeriksa."
            } else if (PakpakWordQuestEngine.isCorrect(
                    round.answerText, currentAnswer
                )
            ) {
                combo++
                bestCombo = maxOf(bestCombo, combo)
                questScore += 100 + (combo.coerceAtMost(5) - 1) * 10
                roundAnswered = true
                feedback = "JAWABAN BENAR! Hebat, kamu berhasil menyusun kata."
            } else {
                wrongAnswers++
                combo = 0
                feedback =
                    "JAWABAN BELUM TEPAT. Coba susun kembali hurufnya. " +
                    "Kesempatan salah: $wrongAnswers."
            }

            updateArenaUi(round)

            if (currentAnswer.isNotBlank()) {
                val correct = roundAnswered
                showQuestFeedbackDialog(
                    correct = correct,
                    detail = if (correct) {
                        "Hebat! Kamu berhasil menyusun kata dengan benar."
                    } else {
                        "Susunan huruf belum tepat. Periksa kembali dan coba lagi."
                    },
                    score = questScore,
                    comboCount = combo
                )
            }
        }
        arenaControls.addView(
            arenaCheckButton,
            fullWidth().apply { setMargins(0, dp(2), 0, dp(2)) }
        )

        arenaNextButton = button(
            if (roundIndex < questRounds.lastIndex) {
                "SOAL BERIKUTNYA"
            } else {
                "LIHAT HASIL"
            },
            palette.gold,
            Color.WHITE
        ) {
            if (roundIndex < questRounds.lastIndex) {
                roundIndex++
                selectedTileIds.clear()
                roundAnswered = false
                hintUsedForRound = false
                feedback = ""
                revealedHint = ""
                render()
            } else {
                finishQuestLevel()
            }
        }
        arenaControls.addView(
            arenaNextButton,
            fullWidth().apply { setMargins(0, dp(4), 0, dp(4)) }
        )

        updateArenaUi(round)
    }


    private fun renderCultureArena(round: QuestRound) {
        arenaTileViews.clear()
        arenaControls.removeAllViews()
        cultureSlotViews.clear()
        cultureSlotLines.clear()
        cultureBankViews.clear()

        val words = round.answerText.trim().split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val totalSlots = words.sumOf { it.length }

        if (cultureStateRoundIndex != roundIndex ||
            cultureSlotTileIds.size != totalSlots
        ) {
            cultureStateRoundIndex = roundIndex
            cultureSlotTileIds.clear()
            cultureSlotFixedChars.clear()
            cultureLockedSlots.clear()
            cultureSlotWordIndices.clear()
            selectedTileIds.clear()

            words.forEachIndexed { wordIndex, word ->
                word.forEach { cultureSlotWordIndices.add(wordIndex) }
            }
            repeat(totalSlots) {
                cultureSlotTileIds.add(null)
                cultureSlotFixedChars.add(null)
            }

            // Tanda hubung merupakan karakter tetap: otomatis terisi dan terkunci.
            var flatIndex = 0
            val letterSlotIndices = mutableListOf<Int>()
            words.forEachIndexed { wordIndex, word ->
                word.forEach { letter ->
                    if (letter == '-') {
                        cultureSlotFixedChars[flatIndex] = '-'
                        cultureLockedSlots.add(flatIndex)
                    } else {
                        letterSlotIndices.add(flatIndex)
                    }
                    flatIndex++
                }
            }

            // Hint otomatis sesuai panjang jawaban (menghitung huruf, bukan '-').
            val letterCount = letterSlotIndices.size
            val autoHintCount = when (letterCount) {
                in 3..5 -> 1
                in 6..7 -> 2
                8 -> 3
                in 9..10 -> 4
                in 11..Int.MAX_VALUE -> 5
                else -> 0
            }
            val positions = if (autoHintCount == 0 || letterSlotIndices.isEmpty()) {
                emptySet()
            } else {
                (1..autoHintCount).map { step ->
                    letterSlotIndices[(step * letterSlotIndices.size) /
                        (autoHintCount + 1)]
                }.toSet()
            }

            val usedIds = mutableSetOf<Int>()
            flatIndex = 0
            words.forEachIndexed { wordIndex, word ->
                word.forEach { letter ->
                    if (flatIndex in positions) {
                        val tile = round.tiles.firstOrNull {
                            it.id !in usedIds &&
                            it.letter != '-' &&
                            it.wordIndex == wordIndex &&
                            it.letter.equals(letter, ignoreCase = true)
                        }
                        if (tile != null) {
                            cultureSlotTileIds[flatIndex] = tile.id
                            cultureLockedSlots.add(flatIndex)
                            usedIds.add(tile.id)
                        }
                    }
                    flatIndex++
                }
            }
            selectedTileIds.addAll(usedIds)
        } else {
            selectedTileIds.clear()
            selectedTileIds.addAll(cultureSlotTileIds.filterNotNull())
        }

        addText(
            content, "${selectedWorld.title}  •  LEVEL $selectedLevel",
            12, palette.gold, true, Gravity.START
        )
        addText(
            content, "SOAL ${roundIndex + 1} DARI ${questRounds.size}",
            13, palette.textPrimary, true, Gravity.START
        )

        val progress = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(palette.surfaceAlt, 8)
        }
        progress.addView(
            View(this).apply { setBackgroundColor(palette.gold) },
            LinearLayout.LayoutParams(
                0, dp(6), (roundIndex + 1).toFloat()
            )
        )
        progress.addView(
            View(this),
            LinearLayout.LayoutParams(
                0, dp(6),
                (questRounds.size - roundIndex - 1)
                    .coerceAtLeast(0).toFloat()
            )
        )
        content.addView(
            progress,
            fullWidth().apply { setMargins(0, dp(4), 0, dp(6)) }
        )

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val scoreCard = statCard("⭐", "SKOR", questScore.toString())
        val comboCard = statCard("🔥", "COMBO", combo.toString())
        val hintCard = statCard("💡", "PETUNJUK", "$hintsUsed/2")
        arenaScoreValue = scoreCard.getChildAt(2) as TextView
        arenaComboValue = comboCard.getChildAt(2) as TextView
        arenaHintValue = hintCard.getChildAt(2) as TextView

        listOf(scoreCard, comboCard, hintCard).forEach {
            stats.addView(
                it,
                LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
            )
        }
        content.addView(stats, fullWidth())

        round.word.category
            ?.takeIf { it.isNotBlank() }
            ?.let { category ->
                val categoryRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                }

                val categoryBadge = TextView(this).apply {
                    text = category
                    textSize = 10f * fontScale
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(palette.gold)
                    background = shape(palette.surfaceAlt, 18)
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    maxLines = 1
                }

                categoryRow.addView(
                    categoryBadge,
                    LinearLayout.LayoutParams(-2, -2)
                )
                content.addView(
                    categoryRow,
                    fullWidth().apply {
                        setMargins(0, dp(5), 0, dp(1))
                    }
                )
            }

        val questionCard = card(Color.rgb(10, 27, 61), palette.gold, 16)
            .apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(9), dp(5), dp(9), dp(5))
            }
        addText(
            questionCard, "PERTANYAAN BUDAYA PAKPAK",
            11, palette.gold, true, Gravity.CENTER
        )
        addText(
            questionCard, round.promptText,
            17, Color.WHITE, true, Gravity.CENTER
        )
        content.addView(
            questionCard,
            fullWidth().apply { setMargins(0, dp(6), 0, dp(5)) }
        )

        addText(
            content, "SUSUN JAWABAN PADA KOLOM HURUF",
            11, palette.textSecondary, true, Gravity.CENTER
        )

        val maxWordLength = words.maxOfOrNull { it.length } ?: 1
        val slotWidth = (
            (contentWidthDp - 28f) / maxWordLength
        ).toInt().coerceIn(22, 42)

        var slotIndex = 0
        words.forEachIndexed { wordIndex, word ->
            val wordRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            word.forEach { _ ->
                val index = slotIndex++
                val column = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(1), dp(1), dp(1), dp(1))
                }
                val letterView = TextView(this).apply {
                    gravity = Gravity.CENTER
                    textSize = 17f * fontScale
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(palette.textPrimary)
                    minHeight = dp(29)
                    isClickable = true
                    setOnClickListener {
                        if (!roundAnswered &&
                            index !in cultureLockedSlots
                        ) {
                            val oldId = cultureSlotTileIds[index]
                            if (oldId != null) {
                                cultureSlotTileIds[index] = null
                                selectedTileIds.remove(oldId)
                                feedback = "Huruf dikembalikan ke tempat pilihan."
                                updateCultureArenaUi(round)
                            }
                        }
                    }
                }
                val underline = View(this).apply {
                    setBackgroundColor(palette.border)
                }
                column.addView(
                    letterView,
                    LinearLayout.LayoutParams(
                        dp(slotWidth), dp(30)
                    )
                )
                column.addView(
                    underline,
                    LinearLayout.LayoutParams(
                        dp((slotWidth - 5).coerceAtLeast(12)), dp(2)
                    )
                )
                wordRow.addView(
                    column,
                    LinearLayout.LayoutParams(
                        dp(slotWidth), dp(35)
                    ).apply {
                        setMargins(dp(1), 0, dp(1), 0)
                    }
                )
                cultureSlotViews.add(letterView)
                cultureSlotLines.add(underline)
            }
            content.addView(
                wordRow,
                fullWidth().apply {
                    setMargins(0, dp(2), 0, dp(2))
                }
            )
        }

        addText(
            content, "PILIHAN HURUF",
            11, palette.textSecondary, true, Gravity.CENTER
        )

        val bankColumns = ((contentWidthDp - 20f) / 44f)
            .toInt().coerceIn(4, 8)
        val bankTileSize = (
            (contentWidthDp - bankColumns * 6f - 16f) / bankColumns
        ).toInt().coerceIn(34, 44)

        round.tiles.filter { it.letter != '-' }.chunked(bankColumns).forEach { tileRow ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            tileRow.forEach { tile ->
                val tileButton = button(
                    tile.letter.uppercaseChar().toString(),
                    palette.surfaceAlt,
                    palette.textPrimary
                ) {
                    if (!roundAnswered &&
                        tile.id !in selectedTileIds
                    ) {
                        val target = cultureSlotWordIndices.indices
                            .firstOrNull { index ->
                                cultureSlotTileIds[index] == null &&
                                cultureSlotFixedChars.getOrNull(index) == null &&
                                index !in cultureLockedSlots
                            }
                        if (target != null) {
                            cultureSlotTileIds[target] = tile.id
                            selectedTileIds.add(tile.id)
                            feedback = "Huruf ditempatkan pada kolom."
                            updateCultureArenaUi(round)
                        }
                    }
                }
                tileButton.textSize = 17f * fontScale
                tileButton.minWidth = 0
                tileButton.minHeight = dp(bankTileSize)
                tileButton.setPadding(0, 0, 0, 0)
                cultureBankViews[tile.id] = tileButton
                row.addView(
                    tileButton,
                    LinearLayout.LayoutParams(
                        dp(bankTileSize), dp(bankTileSize)
                    ).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    }
                )
            }
            content.addView(row, fullWidth())
        }

        arenaHintCard = card(palette.surfaceAlt, palette.gold, 12).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(5), dp(10), dp(5))
        }
        arenaHintText = addText(
            arenaHintCard, "", 12, palette.gold, true, Gravity.START
        )
        arenaControls.addView(
            arenaHintCard,
            fullWidth().apply { setMargins(0, dp(1), 0, dp(2)) }
        )

        arenaFeedbackCard = card(palette.surface, palette.border, 12).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(5), dp(10), dp(5))
        }
        arenaFeedbackText = addText(
            arenaFeedbackCard,
            "Susun jawaban berdasarkan pengetahuan budaya Pakpak.",
            12, palette.textPrimary, true, Gravity.CENTER
        )
        arenaControls.addView(
            arenaFeedbackCard,
            fullWidth().apply { setMargins(0, dp(1), 0, dp(2)) }
        )

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        arenaClearButton = button(
            "HAPUS", palette.surfaceAlt, palette.textPrimary
        ) {
            if (!roundAnswered) {
                cultureSlotTileIds.indices.forEach { index ->
                    if (index !in cultureLockedSlots) {
                        cultureSlotTileIds[index] = null
                    }
                }
                selectedTileIds.clear()
                selectedTileIds.addAll(cultureSlotTileIds.filterNotNull())
                feedback = "Huruf pilihan dikosongkan. Petunjuk tetap terkunci."
                updateCultureArenaUi(round)
            }
        }
        arenaHintButton = button(
            "PETUNJUK", palette.surfaceAlt, palette.gold
        ) {
            if (!roundAnswered && !hintUsedForRound && hintsUsed < 2) {
                val target = cultureSlotTileIds.indices.firstOrNull {
                    cultureSlotTileIds[it] == null &&
                    cultureSlotFixedChars.getOrNull(it) == null &&
                    it !in cultureLockedSlots
                }
                if (target != null) {
                    val wordIndex = cultureSlotWordIndices[target]
                    val word = words[wordIndex]
                    val positionInWord = cultureSlotWordIndices
                        .take(target).count { it == wordIndex }
                    val expectedLetter = word[positionInWord]
                    val tile = round.tiles.firstOrNull {
                        it.id !in selectedTileIds &&
                        it.wordIndex == wordIndex &&
                        it.letter.equals(expectedLetter, ignoreCase = true)
                    }
                    if (tile != null) {
                        cultureSlotTileIds[target] = tile.id
                        cultureLockedSlots.add(target)
                        selectedTileIds.add(tile.id)
                        hintUsedForRound = true
                        hintsUsed++
                        questScore = (questScore - 25).coerceAtLeast(0)
                        revealedHint = "Satu huruf jawaban dibuka sebagai petunjuk."
                        feedback = "Petunjuk digunakan. Lanjutkan menyusun jawaban."
                        updateCultureArenaUi(round)
                    }
                } else {
                    Toast.makeText(
                        this, "Semua kolom sudah terisi.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                Toast.makeText(
                    this,
                    "Petunjuk maksimal 2 kali per level dan 1 kali per soal.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        actions.addView(
            arenaClearButton,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
        )
        actions.addView(
            arenaHintButton,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
        )
        arenaControls.addView(actions, fullWidth())

        arenaCheckButton = button(
            "PERIKSA JAWABAN", palette.gold, Color.WHITE
        ) {
            val complete = cultureSlotTileIds.indices.all { index ->
                cultureSlotTileIds[index] != null ||
                    cultureSlotFixedChars.getOrNull(index) != null
            }
            val answer = cultureBuildAnswer(round)
            if (!complete) {
                feedback = "Isi semua kolom huruf sebelum memeriksa jawaban."
            } else if (PakpakWordQuestEngine.isCorrect(
                    round.answerText, answer
                )
            ) {
                combo++
                bestCombo = maxOf(bestCombo, combo)
                questScore += 100 + (combo.coerceAtMost(5) - 1) * 10
                roundAnswered = true
                feedback = "JAWABAN BENAR! Pengetahuan budaya Pakpakmu hebat."
            } else {
                wrongAnswers++
                combo = 0
                feedback =
                    "JAWABAN BELUM TEPAT. Periksa kembali susunan hurufmu. " +
                    "Kesempatan salah: $wrongAnswers."
            }
            updateCultureArenaUi(round)

            if (complete) {
                val correct = roundAnswered
                showQuestFeedbackDialog(
                    correct = correct,
                    detail = if (correct) {
                        "Hebat! Kamu berhasil menjawab pertanyaan budaya Pakpak."
                    } else {
                        "Jawaban belum tepat. Susun kembali kolom huruf dan coba lagi."
                    },
                    score = questScore,
                    comboCount = combo
                )
            }
        }
        arenaControls.addView(
            arenaCheckButton,
            fullWidth().apply { setMargins(0, dp(2), 0, dp(2)) }
        )

        arenaNextButton = button(
            if (roundIndex < questRounds.lastIndex) {
                "SOAL BERIKUTNYA"
            } else {
                "LIHAT HASIL"
            },
            palette.gold, Color.WHITE
        ) {
            if (roundIndex < questRounds.lastIndex) {
                roundIndex++
                selectedTileIds.clear()
                roundAnswered = false
                hintUsedForRound = false
                feedback = ""
                revealedHint = ""
                cultureStateRoundIndex = -1
                render()
            } else {
                finishQuestLevel()
            }
        }
        arenaControls.addView(
            arenaNextButton,
            fullWidth().apply { setMargins(0, dp(3), 0, dp(3)) }
        )

        updateCultureArenaUi(round)
    }

    private fun cultureBuildAnswer(round: QuestRound): String {
        val words = round.answerText.trim().split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        var offset = 0
        return words.joinToString(" ") { word ->
            val part = buildString {
                repeat(word.length) {
                    val id = cultureSlotTileIds.getOrNull(offset++)
                    val tile = round.tiles.firstOrNull { it.id == id }
                    append(tile?.letter ?: cultureSlotFixedChars.getOrNull(offset - 1) ?: ' ')
                }
            }
            part
        }
    }

    private fun updateCultureArenaUi(round: QuestRound) {
        cultureSlotViews.forEachIndexed { index, view ->
            val id = cultureSlotTileIds.getOrNull(index)
            val tile = round.tiles.firstOrNull { it.id == id }
            view.text = tile?.letter?.uppercaseChar()?.toString()
                ?: cultureSlotFixedChars.getOrNull(index)?.toString().orEmpty()
            view.setTextColor(
                if (index in cultureLockedSlots) palette.gold
                else palette.textPrimary
            )
            view.isEnabled = !roundAnswered &&
                index !in cultureLockedSlots && id != null
            cultureSlotLines.getOrNull(index)?.setBackgroundColor(
                if (index in cultureLockedSlots) palette.gold
                else if (id != null) palette.textPrimary
                else palette.border
            )
        }

        round.tiles.forEach { tile ->
            val view = cultureBankViews[tile.id] ?: return@forEach
            val selected = tile.id in selectedTileIds
            view.background = shape(
                if (selected) palette.gold else palette.surfaceAlt, 10
            )
            view.setTextColor(
                if (selected) Color.WHITE else palette.textPrimary
            )
            view.isEnabled = !selected && !roundAnswered
            view.alpha = if (selected || roundAnswered) 0.45f else 1f
        }

        arenaScoreValue.text = questScore.toString()
        arenaComboValue.text = combo.toString()
        arenaHintValue.text = "$hintsUsed/2"
        arenaHintCard.visibility =
            if (revealedHint.isBlank()) View.GONE else View.VISIBLE
        arenaHintText.text = revealedHint
        arenaFeedbackText.text = feedback.ifBlank {
            "Susun jawaban berdasarkan pengetahuan budaya Pakpak."
        }
        arenaFeedbackText.setTextColor(
            if (roundAnswered) palette.gold
            else if (feedback.startsWith("JAWABAN BELUM TEPAT")) {
                Color.rgb(190, 75, 55)
            } else palette.textPrimary
        )
        arenaFeedbackCard.background = shape(
            if (roundAnswered) palette.surfaceAlt else palette.surface, 12
        )
        arenaCheckButton.visibility =
            if (roundAnswered) View.GONE else View.VISIBLE
        arenaNextButton.visibility =
            if (roundAnswered) View.VISIBLE else View.GONE
        arenaClearButton.isEnabled = !roundAnswered
        arenaHintButton.isEnabled =
            !roundAnswered && !hintUsedForRound && hintsUsed < 2
        arenaClearButton.alpha = if (roundAnswered) 0.5f else 1f
        arenaHintButton.alpha =
            if (arenaHintButton.isEnabled) 1f else 0.5f
    }

    private fun masterChoiceDuration(level: Int): Int = when (level) {
        1 -> 15
        2 -> 14
        3 -> 13
        4, 5 -> 12
        6 -> 11
        7 -> 10
        8 -> 9
        else -> 8
    }

    private fun stopMasterChoiceTimer() {
        masterChoiceHandler.removeCallbacks(masterChoiceTick)
        masterChoiceTimerActive = false
    }

    private fun pauseMasterChoiceTimer() {
        if (masterChoiceTimerActive && !masterChoiceAnswered) {
            masterChoiceTimeLeft = ((masterChoiceDeadline - SystemClock.elapsedRealtime())
                .coerceAtLeast(0L) / 1000L).toInt()
        }
        stopMasterChoiceTimer()
    }

    private fun startMasterChoiceTimer() {
        if (masterChoiceAnswered || masterChoiceTimerActive || masterChoiceTimeLeft <= 0) return
        masterChoiceDeadline = SystemClock.elapsedRealtime() + masterChoiceTimeLeft * 1000L
        masterChoiceTimerActive = true
        masterChoiceHandler.post(masterChoiceTick)
    }

    private fun answerMasterChoice(selected: String?, timedOut: Boolean = false) {
        if (masterChoiceAnswered || roundIndex !in masterChoiceQuestions.indices) return
        stopMasterChoiceTimer()
        val question = masterChoiceQuestions[roundIndex]
        masterChoiceAnswered = true
        masterChoiceSelected = selected
        val correct = selected != null &&
            PakpakWordQuestEngine.isCorrect(question.answerText, selected)

        if (correct) {
            combo++
            bestCombo = maxOf(bestCombo, combo)
            val speedBonus = masterChoiceTimeLeft.coerceAtLeast(0) * 5
            val comboBonus = (combo - 1).coerceAtMost(4) * 25
            val gained = 100 + speedBonus + comboBonus
            questScore += gained
            masterChoiceFeedback = when {
                combo >= 5 -> "PERFECT STREAK! +$gained"
                combo >= 3 -> "COMBO x$combo! +$gained"
                else -> "BENAR! +$gained"
            }
        } else {
            wrongAnswers++
            masterChoiceLives = (masterChoiceLives - 1).coerceAtLeast(0)
            combo = 0
            masterChoiceFeedback = if (timedOut) {
                "WAKTU HABIS! Jawaban: ${question.answerText}"
            } else {
                "BELUM TEPAT. Jawaban: ${question.answerText}"
            }
            if (masterChoiceLives == 0) masterChoiceFailed = true
        }
        render()
    }

    private fun advanceMasterChoiceRound() {
        if (masterChoiceFailed || roundIndex >= masterChoiceQuestions.lastIndex) {
            finishQuestLevel()
            return
        }
        roundIndex++
        masterChoiceAnswered = false
        masterChoiceSelected = null
        masterChoiceFeedback = ""
        masterChoiceTimeLeft = masterChoiceDuration(selectedLevel)
        masterChoiceDeadline = 0L
        masterChoiceTimerActive = false
        render()
    }

    private fun renderMasterChoiceArena() {
        if (masterChoiceQuestions.isEmpty() || roundIndex !in masterChoiceQuestions.indices) {
            page = Page.LEVELS
            render()
            return
        }
        arenaControls.removeAllViews()
        val question = masterChoiceQuestions[roundIndex]
        val compact = contentHeightDp < 650f

        val promptCard = card(palette.navy, palette.gold, 20).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(if (compact) 10 else 16), dp(14), dp(if (compact) 10 else 16))
        }
        addText(content, "MASTER KATA  •  LEVEL $selectedLevel", 12,
            palette.gold, true, Gravity.CENTER)
        addText(content, "RONDE ${roundIndex + 1} / ${masterChoiceQuestions.size}", 12,
            palette.textSecondary, true, Gravity.CENTER)

        val progress = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(palette.surfaceAlt, 8)
        }
        progress.addView(View(this).apply { setBackgroundColor(palette.gold) },
            LinearLayout.LayoutParams(0, dp(5), (roundIndex + 1).toFloat()))
        progress.addView(View(this),
            LinearLayout.LayoutParams(0, dp(5), (masterChoiceQuestions.size - roundIndex - 1).coerceAtLeast(0).toFloat()))
        content.addView(progress, fullWidth().apply { setMargins(0, dp(5), 0, dp(8)) })

        addText(promptCard,
            if (question.direction == QuestDirection.PAKPAK_TO_INDONESIA)
                "APA ARTI KATA PAKPAK INI?" else "APA BAHASA PAKPAK DARI?",
            11, palette.gold, true, Gravity.CENTER)
        addText(promptCard, question.promptText, if (compact) 22 else 26,
            Color.WHITE, true, Gravity.CENTER)
        content.addView(promptCard, fullWidth().apply { setMargins(0, dp(4), 0, dp(8)) })

        val timerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val timerText = TextView(this).apply {
            text = "${masterChoiceTimeLeft}s"
            textSize = 16f * fontScale
            setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        masterChoiceTimerText = timerText
        timerRow.addView(timerText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val bar = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal
        )
        bar.max = masterChoiceDuration(selectedLevel)
        bar.progress = masterChoiceTimeLeft
        bar.progressTintList =
            android.content.res.ColorStateList.valueOf(palette.gold)
        bar.progressBackgroundTintList =
            android.content.res.ColorStateList.valueOf(palette.border)
        masterChoiceTimerBar = bar
        timerRow.addView(bar, LinearLayout.LayoutParams(0, dp(8), 1f).apply {
            setMargins(dp(10), 0, 0, 0)
        })
        content.addView(timerRow, fullWidth().apply { setMargins(0, 0, 0, dp(7)) })

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            statCard("❤️", "NYAWA", "$masterChoiceLives/3"),
            statCard("🔥", "COMBO", combo.toString()),
            statCard("⭐", "SKOR", questScore.toString())
        ).forEach { stats.addView(it, weightedParams()) }
        content.addView(stats, fullWidth().apply { setMargins(0, 0, 0, dp(7)) })

        val choices = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        question.options.chunked(2).forEach { rowOptions ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowOptions.forEach { option ->
                val isCorrectOption = masterChoiceAnswered &&
                    PakpakWordQuestEngine.isCorrect(question.answerText, option)
                val isSelectedWrong = masterChoiceAnswered &&
                    masterChoiceSelected?.let {
                        PakpakWordQuestEngine.isCorrect(it, option)
                    } == true && !isCorrectOption
                val bg = when {
                    isCorrectOption -> palette.success
                    isSelectedWrong -> palette.error
                    else -> palette.surface
                }
                val fg = if (isCorrectOption || isSelectedWrong) Color.WHITE
                    else palette.textPrimary
                val choice = button(option, bg, fg) {
                    if (!masterChoiceAnswered) answerMasterChoice(option)
                }.apply {
                    textSize = (if (compact) 13f else 14f) * fontScale
                    minHeight = dp(if (compact) 54 else 62)
                    setPadding(dp(5), dp(4), dp(5), dp(4))
                    isEnabled = !masterChoiceAnswered
                    alpha = if (masterChoiceAnswered && !isCorrectOption && !isSelectedWrong) 0.62f else 1f
                }
                row.addView(choice, LinearLayout.LayoutParams(0, dp(if (compact) 58 else 66), 1f)
                    .apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
            choices.addView(row, fullWidth())
        }
        content.addView(choices, fullWidth())

        val feedbackCard = card(
            if (masterChoiceAnswered) palette.surfaceAlt else palette.surface,
            if (masterChoiceAnswered) palette.gold else palette.border,
            12
        ).apply { setPadding(dp(10), dp(7), dp(10), dp(7)) }
        addText(feedbackCard,
            masterChoiceFeedback.ifBlank { "Pilih satu jawaban yang paling tepat." },
            12, if (masterChoiceAnswered) palette.textPrimary else palette.textSecondary,
            masterChoiceAnswered, Gravity.CENTER)
        content.addView(feedbackCard, fullWidth().apply { setMargins(0, dp(6), 0, dp(3)) })

        if (masterChoiceAnswered) {
            val label = when {
                masterChoiceFailed -> "LIHAT HASIL"
                roundIndex == masterChoiceQuestions.lastIndex -> "SELESAI • LIHAT HASIL"
                else -> "RONDE BERIKUTNYA  ›"
            }
            arenaControls.addView(button(label, palette.gold, palette.navy) {
                advanceMasterChoiceRound()
            }, fullWidth())
        }
        startMasterChoiceTimer()
    }

    private fun renderMasterArena() {
        if (masterRounds.isEmpty() || roundIndex !in masterRounds.indices) {
            page = Page.LEVELS
            render()
            return
        }

        arenaControls.removeAllViews()
        val pair = masterRounds[roundIndex]
        val compact = contentWidthDp < 390f

        addText(
            content,
            "${selectedWorld.title}  •  MASTER CHALLENGE",
            12, palette.gold, true, Gravity.START
        )
        addText(
            content,
            "RONDE ${roundIndex + 1} DARI ${masterRounds.size}  •  2 ARAH TERJEMAHAN",
            12, palette.textPrimary, true, Gravity.CENTER
        )

        val progress = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(palette.surfaceAlt, 8)
        }
        progress.addView(
            View(this).apply { setBackgroundColor(palette.gold) },
            LinearLayout.LayoutParams(0, dp(6), (roundIndex + 1).toFloat())
        )
        progress.addView(
            View(this),
            LinearLayout.LayoutParams(0, dp(6), (masterRounds.size - roundIndex - 1).coerceAtLeast(0).toFloat())
        )
        content.addView(progress, fullWidth().apply { setMargins(0, dp(4), 0, dp(5)) })

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            statCard("⭐", "SKOR", questScore.toString()),
            statCard("🔥", "COMBO", combo.toString()),
            statCard("💡", "PETUNJUK", "$hintsUsed/2")
        ).forEach { stats.addView(it, weightedParams()) }
        content.addView(stats, fullWidth())

        val columns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        columns.addView(
            createMasterSidePanel(pair.left, true, compact),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, dp(3), dp(3), dp(3))
            }
        )
        columns.addView(
            createMasterSidePanel(pair.right, false, compact),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(3), dp(3), 0, dp(3))
            }
        )
        content.addView(columns, fullWidth())

        if (masterLeftAnswered && masterRightAnswered) {
            content.addView(
                button(
                    if (roundIndex < masterRounds.lastIndex) "LANJUT RONDE BERIKUTNYA" else "LIHAT HASIL MASTER",
                    palette.gold,
                    Color.WHITE
                ) {
                    if (roundIndex < masterRounds.lastIndex) {
                        roundIndex++
                        resetMasterRoundState()
                        render()
                    } else {
                        finishQuestLevel()
                    }
                },
                fullWidth().apply { setMargins(0, dp(5), 0, dp(5)) }
            )
        } else {
            addText(
                content,
                "Selesaikan kedua kolom untuk membuka ronde berikutnya.",
                11, palette.textSecondary, false, Gravity.CENTER
            )
        }
    }

    private fun createMasterSidePanel(
        round: QuestRound,
        isLeft: Boolean,
        compact: Boolean
    ): LinearLayout {
        val selected = if (isLeft) masterLeftSelectedIds else masterRightSelectedIds
        val answered = if (isLeft) masterLeftAnswered else masterRightAnswered
        val hintUsed = if (isLeft) masterLeftHintUsed else masterRightHintUsed
        val hintText = if (isLeft) masterLeftHint else masterRightHint
        val sideFeedback = if (isLeft) masterLeftFeedback else masterRightFeedback
        val panel = card(palette.surface, palette.border, 14).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(6), dp(5), dp(6))
        }

        addText(
            panel,
            if (isLeft) "INDONESIA → PAKPAK" else "PAKPAK → INDONESIA",
            if (compact) 10 else 11,
            palette.gold,
            true,
            Gravity.CENTER
        )

        val prompt = card(Color.rgb(10, 27, 61), palette.gold, 11).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(7), dp(4), dp(7))
        }
        addText(prompt, "${if (isLeft) "ARTI INDONESIA" else "KATA PAKPAK"}", 9, palette.gold, true, Gravity.CENTER)
        addText(prompt, round.promptText, if (compact) 16 else 18, Color.WHITE, true, Gravity.CENTER)
        panel.addView(prompt, fullWidth().apply { setMargins(0, dp(4), 0, dp(5)) })

        val answer = PakpakWordQuestEngine.buildAnswer(round.tiles, selected)
        val answerCard = card(palette.surfaceAlt, palette.gold, 10).apply {
            gravity = Gravity.CENTER
            setPadding(dp(3), dp(8), dp(3), dp(8))
        }
        addText(
            answerCard,
            answer.ifBlank { "SUSUN JAWABAN" },
            if (compact) 15 else 17,
            palette.textPrimary,
            true,
            Gravity.CENTER
        )
        panel.addView(answerCard, fullWidth().apply { setMargins(0, 0, 0, dp(4)) })

        val tileColumns = ((contentWidthDp / 2f - 24f) / 48f).toInt().coerceIn(2, 4)
        val tileSize = ((contentWidthDp / 2f - 18f - tileColumns * 4f) / tileColumns)
            .toInt().coerceIn(44, 48)
        round.tiles.chunked(tileColumns).forEach { tileRow ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            tileRow.forEach { tile ->
                val chosen = selected.contains(tile.id)
                val tileButton = button(
                    tile.letter.uppercaseChar().toString(),
                    if (chosen) palette.gold else palette.surfaceAlt,
                    if (chosen) Color.WHITE else palette.textPrimary
                ) {
                    if (!answered) {
                        if (selected.contains(tile.id)) selected.remove(tile.id) else selected.add(tile.id)
                        render()
                    }
                }.apply {
                    textSize = 15f * fontScale
                    minWidth = 0
                    minHeight = dp(44)
                    setPadding(0, 0, 0, 0)
                    isEnabled = !answered
                    alpha = if (answered) 0.6f else 1f
                }
                row.addView(
                    tileButton,
                    LinearLayout.LayoutParams(dp(tileSize), dp(44)).apply {
                        setMargins(dp(2), dp(2), dp(2), dp(2))
                    }
                )
            }
            panel.addView(row, fullWidth())
        }

        if (hintText.isNotBlank()) {
            addText(panel, hintText, 10, palette.gold, true, Gravity.CENTER)
        }
        if (sideFeedback.isNotBlank()) {
            addText(
                panel,
                sideFeedback,
                10,
                if (answered) palette.gold else if (sideFeedback.startsWith("BELUM TEPAT")) Color.rgb(190, 75, 55) else palette.textSecondary,
                true,
                Gravity.CENTER
            )
        }

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val clear = button("HAPUS", palette.surfaceAlt, palette.textPrimary) {
            if (!answered) {
                selected.clear()
                if (isLeft) masterLeftFeedback = "" else masterRightFeedback = ""
                render()
            }
        }.apply { textSize = 9f * fontScale; setPadding(dp(2), dp(4), dp(2), dp(4)) }
        val hint = button("PETUNJUK", palette.surfaceAlt, palette.gold) {
            useMasterHint(round, isLeft)
        }.apply {
            textSize = 9f * fontScale
            setPadding(dp(2), dp(4), dp(2), dp(4))
            isEnabled = !answered && !hintUsed && hintsUsed < 2
            alpha = if (isEnabled) 1f else 0.45f
        }
        actionRow.addView(clear, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(1), dp(2), dp(2), dp(2)) })
        actionRow.addView(hint, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(2), dp(1), dp(2)) })
        panel.addView(actionRow, fullWidth())

        panel.addView(
            button("PERIKSA", palette.gold, Color.WHITE) {
                checkMasterAnswer(round, isLeft)
            }.apply {
                textSize = 10f * fontScale
                isEnabled = !answered
                alpha = if (answered) 0.45f else 1f
            },
            fullWidth().apply { setMargins(0, dp(2), 0, 0) }
        )
        return panel
    }

    private fun checkMasterAnswer(round: QuestRound, isLeft: Boolean) {
        val selected = if (isLeft) masterLeftSelectedIds else masterRightSelectedIds
        val answered = if (isLeft) masterLeftAnswered else masterRightAnswered
        if (answered) return

        val answer = PakpakWordQuestEngine.buildAnswer(round.tiles, selected)
        if (answer.isBlank()) {
            if (isLeft) {
                masterLeftFeedback = "Pilih huruf terlebih dahulu."
            } else {
                masterRightFeedback = "Pilih huruf terlebih dahulu."
            }
            render()
            return
        }

        val correct = PakpakWordQuestEngine.isCorrect(round.answerText, answer)

        if (correct) {
            combo++
            bestCombo = maxOf(bestCombo, combo)
            questScore += 100 + (combo.coerceAtMost(5) - 1) * 10

            if (isLeft) {
                masterLeftAnswered = true
                masterLeftFeedback = "BENAR!"
            } else {
                masterRightAnswered = true
                masterRightFeedback = "BENAR!"
            }
        } else {
            wrongAnswers++
            combo = 0
            val message = "BELUM TEPAT. Coba lagi."
            if (isLeft) {
                masterLeftFeedback = message
            } else {
                masterRightFeedback = message
            }
        }

        render()

        showQuestFeedbackDialog(
            correct = correct,
            detail = if (correct) {
                if (isLeft) {
                    "Kolom kiri berhasil diselesaikan!"
                } else {
                    "Kolom kanan berhasil diselesaikan!"
                }
            } else {
                "Jawaban kolom ${if (isLeft) "kiri" else "kanan"} belum tepat. " +
                    "Huruf pilihanmu tetap tersimpan."
            },
            score = questScore,
            comboCount = combo
        )
    }

    private fun useMasterHint(round: QuestRound, isLeft: Boolean) {
        val alreadyUsed = if (isLeft) masterLeftHintUsed else masterRightHintUsed
        val answered = if (isLeft) masterLeftAnswered else masterRightAnswered
        if (alreadyUsed || answered || hintsUsed >= 2) {
            Toast.makeText(this, "Petunjuk maksimal 2 kali per level.", Toast.LENGTH_SHORT).show()
            return
        }
        hintsUsed++
        questScore = (questScore - 25).coerceAtLeast(0)
        val hint = "Huruf pertama: ${round.answerText.first().uppercaseChar()}"
        if (isLeft) {
            masterLeftHintUsed = true
            masterLeftHint = hint
        } else {
            masterRightHintUsed = true
            masterRightHint = hint
        }
        render()
    }

    private fun resetMasterRoundState() {
        masterLeftSelectedIds.clear()
        masterRightSelectedIds.clear()
        masterLeftAnswered = false
        masterRightAnswered = false
        masterLeftHintUsed = false
        masterRightHintUsed = false
        masterLeftFeedback = ""
        masterRightFeedback = ""
        masterLeftHint = ""
        masterRightHint = ""
    }

    private fun showQuestFeedbackDialog(
        correct: Boolean,
        detail: String,
        score: Int,
        comboCount: Int
    ) {
        val dialog = Dialog(this)
        val panel = card(palette.surface, palette.gold, 22).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(20), dp(20), dp(18))
            alpha = 0f
            scaleX = 0.92f
            scaleY = 0.92f
        }

        addText(
            panel,
            if (correct) "★  JAWABAN BENAR  ★" else "COBA LAGI",
            19,
            if (correct) palette.gold else Color.rgb(190, 75, 55),
            true,
            Gravity.CENTER
        )

        addText(
            panel,
            detail,
            14,
            palette.textPrimary,
            false,
            Gravity.CENTER
        )

        addText(
            panel,
            "SKOR  $score",
            16,
            palette.textPrimary,
            true,
            Gravity.CENTER
        )

        if (correct && comboCount > 0) {
            addText(
                panel,
                "COMBO  x$comboCount",
                13,
                palette.gold,
                true,
                Gravity.CENTER
            )
        }

        val actionButton = button(
            if (correct) "LANJUTKAN" else "COBA LAGI",
            palette.gold,
            Color.WHITE
        ) {
            dialog.dismiss()
        }

        panel.addView(
            actionButton,
            fullWidth().apply {
                setMargins(0, dp(14), 0, 0)
            }
        )

        dialog.setContentView(panel)
        dialog.setCancelable(true)
        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.TRANSPARENT)
        )

        dialog.show()

        dialog.window?.setBackgroundDrawable(
            ColorDrawable(Color.TRANSPARENT)
        )
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels - dp(40)),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )

        panel.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(190)
            .start()
    }

    private fun updateArenaUi(round: QuestRound) {
        if (selectedWorld == QuestWorld.PAKPAK_CULTURE) {
            updateCultureArenaUi(round)
            return
        }
        if (!::arenaAnswerText.isInitialized) return

        val answer = PakpakWordQuestEngine.buildAnswer(
            round.tiles, selectedTileIds
        )
        arenaAnswerText.text =
            if (answer.isBlank()) "Pilih huruf di bawah" else answer

        round.tiles.forEach { tile ->
            val tileView = arenaTileViews[tile.id] ?: return@forEach
            val selected = selectedTileIds.contains(tile.id)

            tileView.background = shape(
                if (selected) palette.gold else palette.surfaceAlt, 14
            )
            tileView.setTextColor(
                if (selected) Color.WHITE else palette.textPrimary
            )
            tileView.isEnabled = !roundAnswered
            tileView.alpha = if (roundAnswered) 0.65f else 1f
        }

        arenaScoreValue.text = questScore.toString()
        arenaComboValue.text = combo.toString()
        arenaHintValue.text = "$hintsUsed/2"

        arenaHintCard.visibility =
            if (revealedHint.isBlank()) View.GONE else View.VISIBLE
        arenaHintText.text = revealedHint

        arenaFeedbackText.text = feedback.ifBlank {
            "Susun huruf, lalu tekan PERIKSA JAWABAN."
        }
        arenaFeedbackText.setTextColor(
            if (roundAnswered) palette.gold
            else if (feedback.startsWith("JAWABAN BELUM TEPAT")) {
                Color.rgb(190, 75, 55)
            } else {
                palette.textPrimary
            }
        )
        arenaFeedbackCard.background = shape(
            if (roundAnswered) palette.surfaceAlt else palette.surface, 14
        )

        arenaCheckButton.visibility =
            if (roundAnswered) View.GONE else View.VISIBLE
        arenaNextButton.visibility =
            if (roundAnswered) View.VISIBLE else View.GONE
        arenaClearButton.isEnabled = !roundAnswered
        arenaHintButton.isEnabled =
            !roundAnswered && !hintUsedForRound && hintsUsed < 2
        arenaClearButton.alpha = if (roundAnswered) 0.5f else 1f
        arenaHintButton.alpha =
            if (arenaHintButton.isEnabled) 1f else 0.5f
    }

    private fun starsForCurrentLevel(): Int = when {
        selectedWorld == QuestWorld.WORD_MASTER && masterChoiceFailed -> 0
        selectedWorld == QuestWorld.WORD_MASTER && questScore >= 600 -> 3
        selectedWorld == QuestWorld.WORD_MASTER && questScore >= 400 -> 2
        selectedWorld == QuestWorld.WORD_MASTER -> 1
        selectedLevel == 10 && questScore >= 1100 -> 3
        selectedLevel == 10 && questScore >= 800 -> 2
        selectedLevel == 10 -> 1
        questScore >= 600 -> 3
        questScore >= 400 -> 2
        else -> 1
    }

    private fun finishQuestLevel() {
        val stars = starsForCurrentLevel()

        if (!(selectedWorld == QuestWorld.WORD_MASTER && masterChoiceFailed)) {
            PakpakWordQuestProgress.recordLevelResult(
                this,
                selectedWorld,
                selectedLevel,
                stars,
                questScore
            )
        }

        stopMasterChoiceTimer()
        page = Page.RESULTS
        render()
    }

    private fun renderQuestResults() {
        val stars = starsForCurrentLevel()

        val compact = contentHeightDp < 700f

        val resultCard = card(
            Color.rgb(10, 27, 61),
            palette.gold,
            20
        ).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                dp(14),
                if (compact) dp(7) else dp(12),
                dp(14),
                if (compact) dp(7) else dp(12)
            )
        }

        addText(
            resultCard,
            if (selectedWorld == QuestWorld.WORD_MASTER && masterChoiceFailed)
                "MASTER KATA • COBA LAGI"
            else "LEVEL $selectedLevel SELESAI",
            12,
            palette.gold,
            true,
            Gravity.CENTER
        )
        addText(
            resultCard,
            "★".repeat(stars) + "☆".repeat(3 - stars),
            if (compact) 28 else 32,
            Color.rgb(255, 210, 90),
            true,
            Gravity.CENTER
        )
        addText(
            resultCard,
            questScore.toString(),
            if (compact) 26 else 30,
            Color.WHITE,
            true,
            Gravity.CENTER
        )
        addText(
            resultCard,
            "TOTAL SKOR",
            10,
            Color.WHITE,
            true,
            Gravity.CENTER
        )

        content.addView(
            resultCard,
            fullWidth().apply {
                setMargins(0, dp(3), 0, dp(5))
            }
        )

        val statsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        statsRow.addView(
            statCard("🔥", "COMBO", bestCombo.toString()).apply {
                setPadding(dp(5), dp(4), dp(5), dp(4))
            },
            weightedParams()
        )
        statsRow.addView(
            statCard("💡", "PETUNJUK", hintsUsed.toString()).apply {
                setPadding(dp(5), dp(4), dp(5), dp(4))
            },
            weightedParams()
        )
        statsRow.addView(
            statCard("✏️", "KESALAHAN", wrongAnswers.toString()).apply {
                setPadding(dp(5), dp(4), dp(5), dp(4))
            },
            weightedParams()
        )

        content.addView(
            statsRow,
            fullWidth().apply {
                setMargins(0, dp(1), 0, dp(4))
            }
        )

        addText(
            content,
            "KOSAKATA YANG DIPELAJARI",
            12,
            palette.textPrimary,
            true,
            Gravity.START
        ).setPadding(0, dp(3), 0, dp(1))

        if (selectedWorld == QuestWorld.WORD_MASTER && masterChoiceQuestions.isNotEmpty()) {
            masterChoiceQuestions.forEachIndexed { index, question ->
                addText(
                    content,
                    "${index + 1}. ${question.word.pakpak} — ${question.word.indonesia}",
                    if (compact) 12 else 13,
                    palette.textPrimary,
                    false,
                    Gravity.START
                ).setPadding(dp(7), dp(1), dp(7), dp(1))
            }
        } else if (selectedLevel == 10 && masterRounds.isNotEmpty()) {
            masterRounds.forEachIndexed { index, pair ->
                addText(
                    content,
                    "${index + 1}. ${pair.left.word.indonesia} → ${pair.left.word.pakpak}",
                    if (compact) 11 else 12,
                    palette.textPrimary,
                    false,
                    Gravity.START
                ).setPadding(dp(7), dp(1), dp(7), dp(1))
                addText(
                    content,
                    "   ${pair.right.word.pakpak} → ${pair.right.word.indonesia}",
                    if (compact) 11 else 12,
                    palette.textSecondary,
                    false,
                    Gravity.START
                ).setPadding(dp(7), dp(1), dp(7), dp(1))
            }
        } else {
            questRounds.forEachIndexed { index, round ->
                addText(
                    content,
                    "${index + 1}. ${round.word.pakpak} — ${round.word.indonesia}",
                    if (compact) 12 else 13,
                    palette.textPrimary,
                    false,
                    Gravity.START
                ).apply {
                    setPadding(dp(7), dp(1), dp(7), dp(1))
                }
            }
        }

        val replayButton = button(
            "ULANGI LEVEL",
            palette.gold,
            Color.WHITE
        ) {
            startQuestLevel(selectedLevel)
        }.apply {
            textSize = 14f * fontScale
            minHeight = dp(44)
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }

        content.addView(
            replayButton,
            fullWidth().apply {
                setMargins(0, dp(5), 0, dp(3))
            }
        )

        val levelsButton = button(
            "KEMBALI KE DAFTAR LEVEL",
            palette.surfaceAlt,
            palette.textPrimary
        ) {
            page = Page.LEVELS
            render()
        }.apply {
            textSize = 14f * fontScale
            minHeight = dp(44)
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }

        content.addView(levelsButton, fullWidth())
    }

    private fun sectionTitle(text: String) {
        addText(
            content,
            text,
            13,
            palette.textPrimary,
            true,
            Gravity.START
        ).apply {
            setPadding(0, dp(18), 0, dp(8))
        }
    }

    private fun statCard(
        emoji: String,
        title: String,
        value: String
    ): LinearLayout {
        val box = card(palette.surface, palette.border, 16)

        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER
        box.setPadding(dp(8), dp(12), dp(8), dp(12))

        addText(box, emoji, 20, palette.gold, true, Gravity.CENTER)
        addText(box, title, 10, palette.textSecondary, true, Gravity.CENTER)
        addText(box, value, 18, palette.textPrimary, true, Gravity.CENTER)

        return box
    }

    private fun menuCard(
        emoji: String,
        title: String,
        subtitle: String,
        action: () -> Unit
    ): LinearLayout {
        val box = card(palette.surface, palette.border, 16)

        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(12), dp(12), dp(12), dp(12))
        box.isClickable = true
        box.isFocusable = true
        box.setOnClickListener { action() }

        addText(box, emoji, 22, palette.gold, true, Gravity.START)
        addText(box, title, 15, palette.textPrimary, true, Gravity.START)
        addText(box, subtitle, 11, palette.textSecondary, false, Gravity.START)

        return box
    }

    private fun button(
        text: String,
        background: Int,
        foreground: Int,
        action: () -> Unit
    ): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f * fontScale
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(foreground)
        setPadding(dp(10), dp(7), dp(10), dp(7))
        minHeight = dp(44)
        this.background = shape(background, 16)
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun addText(
        parent: LinearLayout,
        text: String,
        size: Int,
        color: Int,
        bold: Boolean,
        gravity: Int
    ): TextView {
        val view = TextView(this).apply {
            this.text = text
            textSize = size * fontScale
            setTextColor(color)
            this.gravity = gravity
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setLineSpacing(dp(2).toFloat(), 1f)
            includeFontPadding = true
        }

        parent.addView(
            view,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
            }
        )

        return view
    }

    private fun card(
        fill: Int,
        stroke: Int,
        radius: Int
    ): LinearLayout = LinearLayout(this).apply {
        background = GradientDrawable().apply {
            setColor(fill)
            setStroke(dp(1), stroke)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun shape(fill: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radius).toFloat()
        }

    private fun fullWidth() =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

    private fun weightedParams() =
        LinearLayout.LayoutParams(0, -2, 1f).apply {
            setMargins(dp(4), dp(4), dp(4), dp(4))
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
