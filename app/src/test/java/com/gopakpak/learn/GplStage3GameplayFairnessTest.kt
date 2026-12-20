package com.gopakpak.learn

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.data.local.WordQuestLevelEntity
import com.gopakpak.learn.ui.screens.CocokkanKataScreen
import com.gopakpak.learn.ui.screens.SusunKalimatScreen
import com.gopakpak.learn.ui.screens.TebakGambarBudayaScreen
import com.gopakpak.learn.ui.screens.TekaTekiScreen
import com.gopakpak.learn.ui.screens.WordQuestEmptyErrorCard
import com.gopakpak.learn.ui.screens.WordQuestScreen
import com.gopakpak.learn.ui.screens.calculateCocokkanKataOutcome
import com.gopakpak.learn.ui.screens.calculateSusunKalimatOutcome
import com.gopakpak.learn.ui.screens.calculateTebakGambarStars
import com.gopakpak.learn.ui.screens.matchWordCasing
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage3GameplayFairnessTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class TestLifecycleOwner(initial: Lifecycle.State) : LifecycleOwner {
        val registry = LifecycleRegistry(this).apply { currentState = initial }
        override val lifecycle: Lifecycle get() = registry
    }

    private fun baseState(
        coins: Int = 500,
        gameSummaries: Map<String, GameSummaryEntity> = emptyMap(),
        wordQuestLevels: Map<String, WordQuestLevelEntity> = emptyMap()
    ): GplUiState = GplUiState(
        profile = LearnerProfileEntity(displayName = "Penguji Tahap 3", coins = coins),
        settings = UserSettingsEntity(darkMode = false, soundEnabled = false),
        gameSummaries = gameSummaries,
        wordQuestLevels = wordQuestLevels
    )

    private fun readNodeText(tag: String): String {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config[SemanticsProperties.Text].joinToString("") { it.text }
    }

    @Test
    fun wordQuestWorld4Level10UsesCultureMasterSessionAndPreservesJson() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val w4Json = context.assets.open("wordquest/world4_budaya_pakpak.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val entries = JSONObject(w4Json).getJSONArray("entries")
        val validIds = mutableSetOf<String>()
        for (i in 0 until entries.length()) {
            val id = entries.getJSONObject(i).optString("id").trim()
            if (id.isNotBlank()) validIds.add(id)
        }

        for (seed in 1..10) {
            val rounds = PakpakWordQuestEngine.createCultureMasterSession(
                context = context,
                roundCount = 5,
                random = Random(seed)
            )
            assertEquals(5, rounds.size)
            assertEquals(5, rounds.mapNotNull { it.word.id }.distinct().size)
            rounds.forEach { round ->
                assertTrue(round.word.id in validIds)
                assertEquals("TANTANGAN MASTER BUDAYA PAKPAK", round.questionLabel)
                assertEquals(QuestDirection.STANDARD, round.direction)
                assertEquals(round.word.pakpak, round.answerText)
                val orderedTileIds = round.tiles.sortedBy { it.answerIndex }.map { it.id }
                val built = PakpakWordQuestEngine.buildAnswerWithHints(
                    answerText = round.answerText,
                    tiles = round.tiles,
                    selectedIds = orderedTileIds,
                    hintedAnswerIndices = emptySet()
                )
                assertTrue(
                    "Tiles should reconstruct '${round.answerText}', got '$built'",
                    PakpakWordQuestEngine.isCorrect(round.answerText, built)
                )
            }
        }

        val unlockedWorld4Lv10 = mapOf(
            "w1_l10" to WordQuestLevelEntity("w1_l10", worldId = 1, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w2_l10" to WordQuestLevelEntity("w2_l10", worldId = 2, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w3_l10" to WordQuestLevelEntity("w3_l10", worldId = 3, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w4_l9" to WordQuestLevelEntity("w4_l9", worldId = 4, level = 9, completed = true, bestStars = 3, bestScore = 500)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                WordQuestScreen(
                    uiState = baseState(wordQuestLevels = unlockedWorld4Lv10),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        val verticalScrollable = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onNode(verticalScrollable).performScrollToNode(hasTestTag("wq_world_4"))
        composeRule.onNodeWithTag("wq_world_4").performClick()
        composeRule.onNode(verticalScrollable).performScrollToNode(hasTestTag("wq_level_10"))
        composeRule.onNodeWithTag("wq_level_10").performClick()

        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("TANTANGAN MASTER BUDAYA PAKPAK").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Budaya Pakpak • Level 10").assertIsDisplayed()
        composeRule.onNodeWithText("Ronde 1/5").assertIsDisplayed()
        composeRule.onNodeWithText("TANTANGAN MASTER BUDAYA PAKPAK").assertIsDisplayed()
    }

    @Test
    fun wordQuestEmptyErrorCardDisplaysActionsWithoutFakeRewards() {
        var backClicks = 0
        var retryClicks = 0
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                WordQuestEmptyErrorCard(
                    worldTitle = "Budaya Pakpak",
                    level = 10,
                    onBackToLevels = { backClicks++ },
                    onRetry = { retryClicks++ }
                )
            }
        }

        composeRule.onNodeWithTag("wq_empty_error_card").assertIsDisplayed()
        composeRule.onNodeWithText("Soal Tidak Tersedia").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("+15 XP", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("+3 Koin", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithContentDescription("Perolehan", substring = true).fetchSemanticsNodes().size)

        composeRule.onNodeWithText("Daftar Level").performClick()
        composeRule.onNodeWithText("Muat Ulang").performClick()
        assertEquals(1, backClicks)
        assertEquals(1, retryClicks)
    }

    @Test
    fun wordQuestWorld5TimerPausesDuringOnPauseAndResumesPreservingSubSecondFraction() {
        val owner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        val unlockedWorld5 = mapOf(
            "w1_l10" to WordQuestLevelEntity("w1_l10", worldId = 1, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w2_l10" to WordQuestLevelEntity("w2_l10", worldId = 2, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w3_l10" to WordQuestLevelEntity("w3_l10", worldId = 3, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w4_l10" to WordQuestLevelEntity("w4_l10", worldId = 4, level = 10, completed = true, bestStars = 3, bestScore = 500)
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                GplAppTheme(darkTheme = false) {
                    WordQuestScreen(
                        uiState = baseState(wordQuestLevels = unlockedWorld5),
                        onPlaySfx = {},
                        onEarnCoins = { _, _ -> },
                        onSpendCoins = { _, _ -> true },
                        onRecordResult = { _, _, _, _, _, _, _ -> },
                        onExitToHub = {}
                    )
                }
            }
        }

        val verticalScrollable = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onNode(verticalScrollable).performScrollToNode(hasTestTag("wq_world_5"))
        composeRule.onNodeWithTag("wq_world_5").performClick()
        composeRule.onNodeWithTag("wq_level_1").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithText("⏱️ 12 dtk").fetchSemanticsNodes().isNotEmpty()
        }

        // Jalankan 500ms foreground (sisa 11.5 dtk -> masih tampil 12 dtk)
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("⏱️ 12 dtk").assertIsDisplayed()

        // Jeda ON_PAUSE selama 5 detik -> timer harus berhenti total
        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(5_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("⏱️ 12 dtk").assertIsDisplayed()

        // ON_RESUME -> hanya butuh ~600ms lagi (total aktif 1.1 dtk) untuk turun ke 11 dtk
        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("⏱️ 11 dtk").assertIsDisplayed()
    }

    @Test
    fun cocokkanKataPreviewTimerPausesDuringOnPauseAndResumesWithSubSecondFraction() {
        val owner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                GplAppTheme(darkTheme = false) {
                    CocokkanKataScreen(
                        uiState = baseState(),
                        onPlaySfx = {},
                        onEarnCoins = { _, _ -> },
                        onSpendCoins = { _, _ -> true },
                        onRecordResult = { _, _, _, _, _, _ -> },
                        onExitToHub = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.onNodeWithText("(3 dtk)", substring = true).assertIsDisplayed()

        // 500ms aktif -> sisa 2.5 dtk (masih tampil 3 dtk)
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("(3 dtk)", substring = true).assertIsDisplayed()

        // Background ON_PAUSE selama 5 detik -> preview tidak habis atau mundur
        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(5_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("(3 dtk)", substring = true).assertIsDisplayed()

        // Resume + 600ms -> sisa 1.9 dtk (tampil 2 dtk)
        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("(2 dtk)", substring = true).assertIsDisplayed()

        // Habiskan sisa preview
        composeRule.mainClock.advanceTimeBy(2_250L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ketuk kata Pakpak di kiri", substring = true).assertIsDisplayed()
    }

    @Test
    fun cocokkanKataAutoMatchFairnessPreventsPureAutoPassAndCapsStars() {
        assertEquals(true to 3, calculateCocokkanKataOutcome(deckSize = 4, mistakes = 0, autoSolvedCount = 0))
        assertEquals(true to 2, calculateCocokkanKataOutcome(deckSize = 4, mistakes = 0, autoSolvedCount = 1))
        assertEquals(true to 1, calculateCocokkanKataOutcome(deckSize = 4, mistakes = 0, autoSolvedCount = 2))
        assertEquals(false to 0, calculateCocokkanKataOutcome(deckSize = 4, mistakes = 0, autoSolvedCount = 3))
        assertEquals(false to 0, calculateCocokkanKataOutcome(deckSize = 4, mistakes = 0, autoSolvedCount = 4))
        assertEquals(true to 1, calculateCocokkanKataOutcome(deckSize = 8, mistakes = 0, autoSolvedCount = 4))
        assertEquals(false to 0, calculateCocokkanKataOutcome(deckSize = 8, mistakes = 0, autoSolvedCount = 5))
        assertEquals(false to 0, calculateCocokkanKataOutcome(deckSize = 4, mistakes = 4, autoSolvedCount = 0))

        var recordedStars = -1
        var recordedPassed: Boolean? = null
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = baseState(coins = 300),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, stars, _, _, passed ->
                        recordedStars = stars
                        recordedPassed = passed
                    },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(3_500L)
        composeRule.waitForIdle()
        composeRule.waitUntil(3_000L) {
            composeRule.onAllNodesWithText("Ketuk kata Pakpak di kiri", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        repeat(4) {
            composeRule.onNodeWithTag("ck_auto_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        composeRule.waitUntil(3_000L) { recordedPassed != null }
        composeRule.onNodeWithText("Gunakan Lebih Sedikit Auto-Match").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 0 dari 3 bintang").assertIsDisplayed()
        assertEquals(false, recordedPassed)
        assertEquals(0, recordedStars)
    }

    @Test
    fun susunKalimatDistractorCasingAndAutoIsiFairnessEnforced() {
        assertEquals("lae", matchWordCasing("LAE", "bapa"))
        assertEquals("Lae", matchWordCasing("lae", "Bapa"))
        assertEquals("LAE", matchWordCasing("Lae", "BAPA"))

        assertEquals(true to 3, calculateSusunKalimatOutcome(totalRounds = 5, correctCount = 5, mistakes = 0, autoFilledCount = 0))
        assertEquals(true to 2, calculateSusunKalimatOutcome(totalRounds = 5, correctCount = 5, mistakes = 0, autoFilledCount = 1))
        assertEquals(true to 1, calculateSusunKalimatOutcome(totalRounds = 5, correctCount = 5, mistakes = 0, autoFilledCount = 2))
        assertEquals(false to 0, calculateSusunKalimatOutcome(totalRounds = 5, correctCount = 5, mistakes = 0, autoFilledCount = 3))

        var recordedStars = -1
        var recordedPassed: Boolean? = null
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                SusunKalimatScreen(
                    uiState = baseState(coins = 300),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, stars, _, _, passed ->
                        recordedStars = stars
                        recordedPassed = passed
                    },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("sk_level_1").performClick()

        // Verifikasi semua 4 opsi pada ronde pertama seragam kelas hurufnya (tidak membocorkan kapital)
        val round1Options = (0..3).map { readNodeText("sk_option_$it") }
        val casingBuckets = round1Options.map { option ->
            val letters = option.filter { it.isLetter() }
            when {
                letters.isNotEmpty() && letters.all { it.isUpperCase() } -> "UPPER"
                option.firstOrNull()?.isUpperCase() == true -> "TITLE"
                else -> "LOWER"
            }
        }
        assertEquals(
            "Options must share casing template (${round1Options.joinToString()})",
            1,
            casingBuckets.distinct().size
        )

        // Gunakan Auto-Isi 3 kali + selesaikan 2 ronde tersisa (manual maksimal 2 < 3 -> gagal)
        repeat(3) {
            composeRule.onNodeWithTag("sk_auto_button").performScrollTo().performClick()
            composeRule.onNodeWithTag("sk_next_button").performScrollTo().performClick()
        }
        repeat(2) {
            composeRule.onNodeWithTag("sk_option_0").performScrollTo().performClick()
            composeRule.onNodeWithTag("sk_next_button").performScrollTo().performClick()
        }

        composeRule.onNodeWithText("Belum Tuntas — Coba Lagi!").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 0 dari 3 bintang").assertIsDisplayed()
        assertEquals(false, recordedPassed)
        assertEquals(0, recordedStars)
    }

    @Test
    fun tebakGambarShutterPausesDuringOnPauseAndCalibratesFourQuestionStars() {
        assertEquals(0, calculateTebakGambarStars(0, minToPass = 2, totalQuestions = 4))
        assertEquals(0, calculateTebakGambarStars(1, minToPass = 2, totalQuestions = 4))
        assertEquals(1, calculateTebakGambarStars(2, minToPass = 2, totalQuestions = 4))
        assertEquals(2, calculateTebakGambarStars(3, minToPass = 2, totalQuestions = 4))
        assertEquals(3, calculateTebakGambarStars(4, minToPass = 2, totalQuestions = 4))

        assertEquals(2, calculateTebakGambarStars(2, minToPass = 2, totalQuestions = 3))
        assertEquals(3, calculateTebakGambarStars(3, minToPass = 2, totalQuestions = 3))

        val owner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                GplAppTheme(darkTheme = false) {
                    TebakGambarBudayaScreen(
                        uiState = baseState(),
                        onPlaySfx = {},
                        onEarnCoins = { _, _ -> },
                        onSpendCoins = { _, _ -> true },
                        onRecordResult = { _, _, _, _, _, _ -> },
                        onExitToHub = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tg_level_1").performClick()
        composeRule.onNodeWithText("Bonus Cepat +105").assertIsDisplayed()

        // Maju 540ms lalu jeda ON_PAUSE selama 10 detik -> tidak ada kisi yang boleh terbuka saat jeda
        composeRule.mainClock.advanceTimeBy(540L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bonus Cepat +105").assertIsDisplayed()

        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(10_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bonus Cepat +105").assertIsDisplayed()

        // ON_RESUME dan lanjutkan 900ms (total aktif 1440ms >= 1350ms) -> 1 kisi terbuka (+90)
        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(900L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bonus Cepat +90").assertIsDisplayed()
    }

    @Test
    fun tekaTekiZeroLivesAlwaysRecordsFailureAndZeroStars() {
        var recordedStars = -1
        var recordedPassed: Boolean? = null
        val wrongAnswersLv1 = listOf("Delleng", "Lias ate", "Babo", "Puhun")

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TekaTekiScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, stars, _, _, passed ->
                        recordedStars = stars
                        recordedPassed = passed
                    },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("tt_level_1").performClick()
        repeat(3) {
            val targetWrong = wrongAnswersLv1.first { wrong ->
                composeRule.onAllNodesWithText(wrong).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetWrong).performScrollTo().performClick()
            composeRule.onNodeWithTag("tt_next_button").performScrollTo().performClick()
        }

        composeRule.onNodeWithTag("tt_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("Nyawa Lentera Habis!").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 0 dari 3 bintang").assertIsDisplayed()
        assertFalse(recordedPassed ?: true)
        assertEquals(0, recordedStars)
    }
}
