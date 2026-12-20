package com.gopakpak.learn

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.HistoryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.encyclopedia.ui.components.mapEncyclopediaDrawable
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.ui.screens.TebakGambarBudayaScreen
import com.gopakpak.learn.ui.screens.calculateTebakGambarStars
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplTebakGambarBudayaFixTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun launchTebakGambarScreen(
        unlockedLevel: Int = 3,
        completedKeys: Set<String> = emptySet(),
        onSpendCoins: suspend (Int, String) -> Boolean = { _, _ -> true },
        onRecordResult: (Int, Int, Int, Int, Int, Boolean) -> Unit = { _, _, _, _, _, _ -> }
    ) {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Penguji", coins = 200),
            settings = UserSettingsEntity(darkMode = false, soundEnabled = false),
            gameSummaries = mapOf(
                "tebak_gambar" to GameSummaryEntity(
                    gameId = "tebak_gambar",
                    unlockedLevel = unlockedLevel,
                    bestScore = 450
                )
            ),
            completedContentKeys = completedKeys
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TebakGambarBudayaScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = onSpendCoins,
                    onRecordResult = onRecordResult,
                    onExitToHub = {}
                )
            }
        }
    }

    @Test
    fun allTenBudayaImagesResolveFromNodpiWithoutUpscalingAndLoadInSlicerAndEncyclopedia() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = context.resources

        val expectedDimensions = mapOf(
            "img_budaya_borgot" to (1200 to 896),
            "img_budaya_busana_pakpak" to (1600 to 1200),
            "img_budaya_gerga_beraspati" to (1200 to 896),
            "img_budaya_gung" to (1200 to 896),
            "img_budaya_kalondang" to (1600 to 1200),
            "img_budaya_mejan" to (1600 to 1200),
            "img_budaya_oles" to (1200 to 896),
            "img_budaya_pelleng" to (1600 to 1200),
            "img_budaya_runggu" to (1200 to 896),
            "img_budaya_sopo_mbelin" to (1600 to 1200)
        )

        expectedDimensions.forEach { (name, expectedSize) ->
            val resId = mapEncyclopediaDrawable(name)
            assertNotNull("Missing encyclopedia drawable mapping for $name", resId)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, resId!!, bounds)
            assertEquals("Width mismatch for $name", expectedSize.first, bounds.outWidth)
            assertEquals("Height mismatch for $name", expectedSize.second, bounds.outHeight)
        }

        val sliced = PuzzleBitmapSlicer.loadDrawablePuzzleAssets(
            resources = resources,
            imageRes = R.drawable.img_budaya_sopo_mbelin,
            cols = 3,
            rows = 3
        )
        assertNotNull(sliced)
        assertEquals(9, sliced!!.tiles.size)
    }

    @Test
    fun rapidDoubleTapOnPaidPeekAndFiftyFiftyOnlyTriggersSingleSpendAndLocksBothButtons() {
        val firstSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        launchTebakGambarScreen(
            onSpendCoins = { _, _ ->
                spendCalls++
                firstSpend.await()
            }
        )

        composeRule.onNodeWithTag("tg_level_1").performClick()

        // First peek is free -> does not invoke onSpendCoins
        composeRule.onNodeWithTag("tg_peek_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, spendCalls)

        // Second peek costs 10 coins and waits on firstSpend
        composeRule.onNodeWithTag("tg_peek_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) { spendCalls == 1 }

        // While in flight, BOTH peek and 50:50 buttons must be disabled
        composeRule.onNodeWithTag("tg_peek_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").assertIsNotEnabled()

        firstSpend.complete(true)
        composeRule.waitForIdle()
        assertEquals(1, spendCalls)

        composeRule.onNodeWithTag("tg_fifty_fifty_btn").assertIsEnabled()
    }

    @Test
    fun rapidDoubleTapOnFiftyFiftyLocksButtonsAndHandlesFailureAndExceptionSafely() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var mode = "DEFER" // DEFER -> FAIL -> THROW
        launchTebakGambarScreen(
            onSpendCoins = { _, _ ->
                spendCalls++
                when (mode) {
                    "DEFER" -> deferredSpend.await()
                    "FAIL" -> false
                    else -> throw IllegalStateException("Simulated coin error")
                }
            }
        )

        composeRule.onNodeWithTag("tg_level_1").performClick()

        // Double tap on 50:50 while deferred is pending
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) { spendCalls == 1 }
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("tg_peek_btn").assertIsNotEnabled()

        // Reject first attempt with false -> hintInFlight resets, hint NOT applied
        mode = "FAIL"
        deferredSpend.complete(false)
        composeRule.waitForIdle()

        assertEquals(1, spendCalls)
        composeRule.onNodeWithText("Koin tidak cukup (butuh 15 koin).").assertIsDisplayed()
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").assertIsEnabled()
        composeRule.onNodeWithTag("tg_peek_btn").assertIsEnabled()
        for (i in 0..3) {
            composeRule.onNodeWithTag("tg_option_$i").assertExists()
        }

        // Exception during onSpendCoins -> hintInFlight resets in finally, hint NOT applied
        mode = "THROW"
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(2, spendCalls)
        composeRule.onNodeWithText("Transaksi koin gagal diproses.").assertIsDisplayed()
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").assertIsEnabled()
        for (i in 0..3) {
            composeRule.onNodeWithTag("tg_option_$i").assertExists()
        }
    }

    @Test
    fun hintCompletedAfterOptionChosenDoesNotApplyHiddenOptions() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        launchTebakGambarScreen(
            onSpendCoins = { _, _ ->
                spendCalls++
                deferredSpend.await()
            }
        )

        composeRule.onNodeWithTag("tg_level_1").performClick()
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) { spendCalls == 1 }

        // User answers while coin transaction is still in flight
        composeRule.onNodeWithTag("tg_option_0").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Transaction finishes true AFTER chosenOption != null
        deferredSpend.complete(true)
        composeRule.waitForIdle()

        // All 4 options must still exist (50:50 must NOT apply post-answer)
        for (i in 0..3) {
            composeRule.onNodeWithTag("tg_option_$i").assertExists()
        }
        composeRule.onNodeWithTag("tg_next_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun level3CompletionPersistsSeparatelySurvivesFailureAndBackfillsLegacyProgress() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()

        repo.resetGameProgress("tebak_gambar")
        assertFalse(GplRepository.bonusGameLevelKey("tebak_gambar", 3) in repo.completedContentKeysFlow.first())

        // Pass Level 1 & Level 2 -> Level 3 is unlocked, NOT yet completed
        repo.recordBonusGameResult(
            gameId = "tebak_gambar",
            level = 1,
            maxLevel = 3,
            score = 450,
            stars = 3,
            correctCount = 3,
            mistakes = 1,
            passed = true,
            historyType = "Game Budaya",
            historyTitle = "Tebak Gambar Budaya Lv.1",
            detail = "Skor 450 • 3 bintang"
        )
        repo.recordBonusGameResult(
            gameId = "tebak_gambar",
            level = 2,
            maxLevel = 3,
            score = 410,
            stars = 3,
            correctCount = 3,
            mistakes = 0,
            passed = true,
            historyType = "Game Budaya",
            historyTitle = "Tebak Gambar Budaya Lv.2",
            detail = "Skor 410 • 3 bintang"
        )

        assertEquals(3, repo.gameSummariesFlow.first()["tebak_gambar"]?.unlockedLevel)
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 1) in repo.completedContentKeysFlow.first())
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 2) in repo.completedContentKeysFlow.first())
        assertFalse(GplRepository.bonusGameLevelKey("tebak_gambar", 3) in repo.completedContentKeysFlow.first())

        // Complete Level 3 -> persisted in completed_content
        repo.recordBonusGameResult(
            gameId = "tebak_gambar",
            level = 3,
            maxLevel = 3,
            score = 480,
            stars = 3,
            correctCount = 3,
            mistakes = 0,
            passed = true,
            historyType = "Game Budaya",
            historyTitle = "Tebak Gambar Budaya Lv.3",
            detail = "Skor 480 • 3 bintang"
        )
        assertEquals(3, repo.gameSummariesFlow.first()["tebak_gambar"]?.unlockedLevel)
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 3) in repo.completedContentKeysFlow.first())

        // Replaying Level 3 and failing must NOT clear Level 3 completion or unlockedLevel
        repo.recordBonusGameResult(
            gameId = "tebak_gambar",
            level = 3,
            maxLevel = 3,
            score = 0,
            stars = 0,
            correctCount = 0,
            mistakes = 3,
            passed = false,
            historyType = "Game Budaya",
            historyTitle = "Tebak Gambar Budaya Lv.3",
            detail = "Latihan skor 0"
        )
        assertEquals(3, repo.gameSummariesFlow.first()["tebak_gambar"]?.unlockedLevel)
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 3) in repo.completedContentKeysFlow.first())

        // Simulate app restart reading directly from Room database
        val db = GplDatabase.getInstance(context)
        assertTrue(db.completedContentDao().exists(GplRepository.bonusGameLevelKey("tebak_gambar", 3)))

        // Simulate legacy user upgrade: delete level keys, clear backfill flag, keep summary + Lv.3 passed history
        repo.resetGameProgress("tebak_gambar")
        db.gameSummaryDao().upsert(GameSummaryEntity(gameId = "tebak_gambar", gamesPlayed = 4, bestScore = 480, unlockedLevel = 3))
        db.historyDao().insert(
            HistoryEntity(
                type = "Game Budaya",
                title = "Tebak Gambar Budaya Lv.3",
                detail = "Skor 480 • 3 bintang"
            )
        )
        db.completedContentDao().deleteByPrefix("meta:tebak_gambar:%")

        repo.ensureInitialized()
        val keysAfterUpgrade = repo.completedContentKeysFlow.first()
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 1) in keysAfterUpgrade)
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 2) in keysAfterUpgrade)
        assertTrue(GplRepository.bonusGameLevelKey("tebak_gambar", 3) in keysAfterUpgrade)

        repo.resetGameProgress("tebak_gambar")
    }

    @Test
    fun level3CardDistinguishesUnlockedPlayingAndCompletedStates() {
        // Unlocked but NOT completed -> no checkmark, button says "Mainkan"
        launchTebakGambarScreen(
            unlockedLevel = 3,
            completedKeys = setOf(
                GplRepository.bonusGameLevelKey("tebak_gambar", 1),
                GplRepository.bonusGameLevelKey("tebak_gambar", 2)
            )
        )

        composeRule.onNodeWithText("Level 1 • Ikon Budaya Pakpak ✓").assertIsDisplayed()
        composeRule.onNodeWithText("Level 2 • Busana & Alat Musik ✓").assertIsDisplayed()
        composeRule.onNodeWithText("Level 3 • Ornamen & Kearifan").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithText("Ulangi").fetchSemanticsNodes().size)
        assertEquals(1, composeRule.onAllNodesWithText("Mainkan").fetchSemanticsNodes().size)
        assertEquals(2, composeRule.onAllNodesWithText("3 Soal Gambar Misteri + Fakta Budaya").fetchSemanticsNodes().size)

        // Tap Level 3 -> Playing state
        composeRule.onNodeWithTag("tg_level_3").performClick()
        composeRule.onNodeWithText("Tebak Gambar • Level 3").assertIsDisplayed()
        composeRule.onNodeWithText("Gambar 1/3").assertIsDisplayed()
    }

    @Test
    fun level3CardShowsCheckmarkAndUlangiWhenCompleted() {
        launchTebakGambarScreen(
            unlockedLevel = 3,
            completedKeys = setOf(
                GplRepository.bonusGameLevelKey("tebak_gambar", 1),
                GplRepository.bonusGameLevelKey("tebak_gambar", 2),
                GplRepository.bonusGameLevelKey("tebak_gambar", 3)
            )
        )

        composeRule.onNodeWithText("Level 3 • Ornamen & Kearifan ✓").assertIsDisplayed()
        assertEquals(3, composeRule.onAllNodesWithText("Ulangi").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Mainkan").fetchSemanticsNodes().size)
    }

    @Test
    fun starRatingRuleDependsOnlyOnCorrectCountNotMistakes() {
        assertEquals(0, calculateTebakGambarStars(0))
        assertEquals(0, calculateTebakGambarStars(1))
        assertEquals(2, calculateTebakGambarStars(2))
        assertEquals(3, calculateTebakGambarStars(3))
        assertEquals(3, calculateTebakGambarStars(4))

        var recordedStars = -1
        var recordedCorrect = -1
        var recordedMistakes = -1
        var recordedPassed: Boolean? = null

        launchTebakGambarScreen(
            unlockedLevel = 3,
            onRecordResult = { _, _, stars, correctCount, mistakes, passed ->
                recordedStars = stars
                recordedCorrect = correctCount
                recordedMistakes = mistakes
                recordedPassed = passed
            }
        )

        // Play Level 1 (4 questions): answer 3 correctly + 1 wrong -> must earn 2 stars (4q calibrated: 2/4->1★, 3/4->2★, 4/4->3★)
        val rightAnswersLv1 = listOf("Sopo Mbelin", "Pelleng", "Kalondang", "Mejan")
        val wrongAnswersLv1 = listOf("Rabi Munduk", "Ikan Binennem", "Merapi-api", "Binangun")

        composeRule.onNodeWithTag("tg_level_1").performClick()

        for (round in 0 until 4) {
            val pickWrong = round == 0
            val candidates = if (pickWrong) wrongAnswersLv1 else rightAnswersLv1
            val targetText = candidates.first { candidate ->
                composeRule.onAllNodesWithText(candidate).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetText).performScrollTo().performClick()
            composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        }

        composeRule.onNodeWithTag("tg_result_card").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 2 dari 3 bintang").assertIsDisplayed()
        composeRule.onNodeWithText("Skor:", substring = true).assertTextContains("Benar: 3/4", substring = true)

        assertEquals(3, recordedCorrect)
        assertEquals(1, recordedMistakes)
        assertEquals(2, recordedStars)
        assertEquals(true, recordedPassed)
    }

    @Test
    fun level2TwoCorrectOneMistakeEarnsTwoStarsConsistently() {
        var recordedStars = -1
        var recordedCorrect = -1
        var recordedMistakes = -1
        var recordedPassed: Boolean? = null

        launchTebakGambarScreen(
            unlockedLevel = 3,
            onRecordResult = { _, _, stars, correctCount, mistakes, passed ->
                recordedStars = stars
                recordedCorrect = correctCount
                recordedMistakes = mistakes
                recordedPassed = passed
            }
        )

        val rightAnswersLv2 = listOf("Oles", "Merapi-api", "Gung")
        val wrongAnswersLv2 = listOf("Nakan Pagit", "Cina Tuyung", "Tongket")

        composeRule.onNodeWithTag("tg_level_2").performClick()

        for (round in 0 until 3) {
            val pickWrong = round == 1
            val candidates = if (pickWrong) wrongAnswersLv2 else rightAnswersLv2
            val targetText = candidates.first { candidate ->
                composeRule.onAllNodesWithText(candidate).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetText).performScrollTo().performClick()
            composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        }

        composeRule.onNodeWithTag("tg_result_card").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 2 dari 3 bintang").assertIsDisplayed()
        assertEquals(2, recordedCorrect)
        assertEquals(1, recordedMistakes)
        assertEquals(2, recordedStars)
        assertEquals(true, recordedPassed)
    }

    @Test
    fun level3OneCorrectTwoMistakesEarnsZeroStarsAndFailedZeroCorrectEarnsZeroStars() {
        var recordedStars = -1
        var recordedCorrect = -1
        var recordedMistakes = -1
        var recordedPassed: Boolean? = null

        launchTebakGambarScreen(
            unlockedLevel = 3,
            onRecordResult = { _, _, stars, correctCount, mistakes, passed ->
                recordedStars = stars
                recordedCorrect = correctCount
                recordedMistakes = mistakes
                recordedPassed = passed
            }
        )

        val rightAnswersLv3 = listOf("Gerga Beraspati", "Borgot", "Runggu")
        val wrongAnswersLv3 = listOf("Gerga Nengger", "Merbayo", "Meniktik")

        composeRule.onNodeWithTag("tg_level_3").performClick()

        // 1 correct + 2 mistakes (< minToPass 2) -> 0 stars, passed = false
        for (round in 0 until 3) {
            val pickWrong = round != 0
            val candidates = if (pickWrong) wrongAnswersLv3 else rightAnswersLv3
            val targetText = candidates.first { candidate ->
                composeRule.onAllNodesWithText(candidate).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetText).performScrollTo().performClick()
            composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        }

        composeRule.onNodeWithTag("tg_result_card").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 0 dari 3 bintang").assertIsDisplayed()
        composeRule.onNodeWithText("Belum Tuntas — Coba Lagi!").assertIsDisplayed()
        assertEquals(1, recordedCorrect)
        assertEquals(2, recordedMistakes)
        assertEquals(0, recordedStars)
        assertEquals(false, recordedPassed)

        // Replay Level 3 with 0 correct + 3 mistakes -> 0 stars, passed = false
        composeRule.onNodeWithText("Main Lagi").performScrollTo().performClick()
        for (round in 0 until 3) {
            val targetText = wrongAnswersLv3.first { candidate ->
                composeRule.onAllNodesWithText(candidate).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetText).performScrollTo().performClick()
            composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        }

        composeRule.onNodeWithTag("tg_result_card").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 0 dari 3 bintang").assertIsDisplayed()
        assertEquals(0, recordedCorrect)
        assertEquals(3, recordedMistakes)
        assertEquals(0, recordedStars)
        assertEquals(false, recordedPassed)
    }
}
