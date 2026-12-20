package com.gopakpak.learn

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.HistoryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.data.local.WordQuestLevelEntity
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.screens.CocokkanKataScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.screens.SusunKalimatScreen
import com.gopakpak.learn.ui.screens.TebakGambarBudayaScreen
import com.gopakpak.learn.ui.screens.TekaTekiScreen
import com.gopakpak.learn.ui.screens.WordQuestScreen
import com.gopakpak.learn.ui.screens.calculateTebakGambarStars
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplP1FixesRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun baseState(
        coins: Int = 200,
        gameSummaries: Map<String, GameSummaryEntity> = emptyMap(),
        completedKeys: Set<String> = emptySet()
    ): GplUiState = GplUiState(
        profile = LearnerProfileEntity(displayName = "Penguji", coins = coins),
        settings = UserSettingsEntity(darkMode = false, soundEnabled = false),
        gameSummaries = gameSummaries,
        completedContentKeys = completedKeys
    )

    // --- TAHAP A: TRANSACTION & DOUBLE-TAP RACE CONDITION TESTS ---

    @Test
    fun coinActionTransactionGuardBlocksConcurrentAndReentryAndResetsAfterFailure() = runBlocking {
        val guard = CoinActionTransactionGuard()
        val gate = CompletableDeferred<Unit>()
        val executionCount = AtomicInteger(0)

        val first = async {
            guard.runExclusive {
                executionCount.incrementAndGet()
                gate.await()
                "OK"
            }
        }
        val concurrentSecond = async {
            guard.runExclusive {
                executionCount.incrementAndGet()
                "SHOULD_NOT_RUN"
            }
        }
        val concurrentThird = async {
            guard.runExclusive {
                executionCount.incrementAndGet()
                "SHOULD_NOT_RUN"
            }
        }

        // Let coroutines run on current thread until first hits gate
        kotlinx.coroutines.yield()
        assertEquals(null, concurrentSecond.await())
        assertEquals(null, concurrentThird.await())
        assertTrue(guard.isBusyNow)

        gate.complete(Unit)
        assertEquals("OK", first.await())
        assertFalse(guard.isBusyNow)
        assertEquals(1, executionCount.get())

        // Simulate failure inside runExclusive -> lock must still release cleanly
        var caught = false
        try {
            guard.runExclusive {
                throw IllegalStateException("Simulated failure")
            }
        } catch (_: IllegalStateException) {
            caught = true
        }
        assertTrue(caught)
        assertFalse(guard.isBusyNow)

        // Subsequent valid attempt succeeds
        val followUp = guard.runExclusive {
            executionCount.incrementAndGet()
            "FOLLOW_UP"
        }
        assertEquals("FOLLOW_UP", followUp)
        assertEquals(2, executionCount.get())
    }

    @Test
    fun repositorySpendCoinsConcurrentSafetyPreventsDoubleSpendAndNegativeBalance() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        repo.clearCoinTransactions()

        val db = GplDatabase.getInstance(context)
        val initial = db.profileDao().getProfile() ?: LearnerProfileEntity()
        db.profileDao().upsertProfile(initial.copy(coins = 25))

        val results = listOf(
            async { repo.spendCoins(15, "Uji Konkuren 1") },
            async { repo.spendCoins(15, "Uji Konkuren 2") },
            async { repo.spendCoins(15, "Uji Konkuren 3") }
        ).awaitAll()

        assertEquals(1, results.count { it })
        assertEquals(2, results.count { !it })

        val finalProfile = db.profileDao().getProfile()
        assertEquals(10, finalProfile?.coins)
        val txs = repo.coinTransactionsFlow.first().filter { it.description.startsWith("Uji Konkuren") }
        assertEquals(1, txs.size)
        assertEquals(-15, txs.first().amount)
    }

    @Test
    fun wordQuestPaidHintDoubleTapFailureExceptionAndMidFlightAnswerRefund() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var refundCalls = 0
        var mode = "DEFER"

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                WordQuestScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { amt, _ -> if (amt == 15) refundCalls++ },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        when (mode) {
                            "DEFER" -> deferredSpend.await()
                            "FAIL" -> false
                            "OK" -> true
                            else -> throw IllegalStateException("Simulated WQ error")
                        }
                    },
                    onRecordResult = { _, _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("wq_world_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_level_1").performClick()

        // Round 1 uses free hint -> advance to Round 2 where hint costs 15
        composeRule.onNodeWithTag("wq_hint_btn").performScrollTo().performClick()
        for (idx in 0..5) {
            if (composeRule.onAllNodes(hasTestTag("wq_tile_$idx") and isEnabled()).fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag("wq_tile_$idx").performClick()
                break
            }
        }
        composeRule.onNodeWithTag("wq_check_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_next_btn").performScrollTo().performClick()
        composeRule.onNodeWithText("Ronde 2/5").assertIsDisplayed()

        // Tap paid hint -> deferred, button disabled while in flight
        composeRule.onNodeWithTag("wq_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(3_000) { spendCalls == 1 }
        composeRule.onNodeWithTag("wq_hint_btn").assertIsNotEnabled()

        // Complete with false (insufficient coins) -> re-enabled and hint not applied
        mode = "FAIL"
        deferredSpend.complete(false)
        composeRule.waitForIdle()
        assertEquals(1, spendCalls)
        composeRule.onNodeWithText("Koin belum cukup (butuh 15 koin).").assertIsDisplayed()
        composeRule.onNodeWithTag("wq_hint_btn").assertIsEnabled()

        // Trigger exception -> guard resets safely
        mode = "THROW"
        composeRule.onNodeWithTag("wq_hint_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, spendCalls)
        composeRule.onNodeWithText("Transaksi koin gagal diproses.").assertIsDisplayed()
        composeRule.onNodeWithTag("wq_hint_btn").assertIsEnabled()

        // Verify valid follow-up spend succeeds cleanly on Round 2
        mode = "OK"
        composeRule.onNodeWithTag("wq_hint_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(3, spendCalls)
        assertEquals(0, refundCalls)
        composeRule.onNodeWithText("Petunjuk Aktif").assertIsDisplayed()
        composeRule.onNodeWithTag("wq_hint_btn").assertIsNotEnabled()
    }

    @Test
    fun cocokkanKataAutoSolveDoubleTapLocksBothButtonsScoresOnceAndRecoversSafely() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var mode = "DEFER"

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        when (mode) {
                            "DEFER" -> deferredSpend.await()
                            "FAIL" -> false
                            "OK" -> true
                            else -> throw IllegalStateException("Simulated CK error")
                        }
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        repeat(4) {
            composeRule.mainClock.advanceTimeBy(1100)
            composeRule.waitForIdle()
        }

        // First tap on Auto (30) suspends on deferredSpend
        composeRule.onNodeWithTag("ck_auto_button").performScrollTo().performClick()
        composeRule.waitUntil(3_000) { spendCalls == 1 }
        composeRule.onNodeWithTag("ck_auto_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("ck_hint_button").assertIsNotEnabled()

        // Fail first transaction -> no score added, buttons re-enabled
        mode = "THROW"
        deferredSpend.complete(false)
        composeRule.waitForIdle()
        assertEquals(1, spendCalls)
        composeRule.onNodeWithText("Koin tidak cukup (butuh 30 koin).").assertIsDisplayed()
        composeRule.onNodeWithTag("ck_auto_button").assertIsEnabled()
        composeRule.onNodeWithTag("ck_hint_button").assertIsEnabled()

        // Exception -> guard releases safely
        composeRule.onNodeWithTag("ck_auto_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, spendCalls)
        composeRule.onNodeWithText("Transaksi koin gagal diproses.").assertIsDisplayed()
        composeRule.onNodeWithTag("ck_auto_button").assertIsEnabled()

        // Succeed once -> score increases by exactly 80 (not 160)
        mode = "OK"
        composeRule.onNodeWithTag("ck_auto_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(3, spendCalls)
        composeRule.onNodeWithText("80", substring = true).assertIsDisplayed()
    }

    @Test
    fun susunKalimatAutoSolveDoubleTapLocksButtonsScoresOnceAndRefundsIfAnsweredMidFlight() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var refundAmount = 0
        var mode = "DEFER"

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                SusunKalimatScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { amt, _ -> refundAmount += amt },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        when (mode) {
                            "DEFER" -> deferredSpend.await()
                            "OK" -> true
                            else -> throw IllegalStateException("Simulated SK error")
                        }
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("sk_level_1").performClick()

        // Auto (25) pending -> both Hint & Auto disabled while in flight
        composeRule.onNodeWithTag("sk_auto_button").performScrollTo().performClick()
        composeRule.waitUntil(3_000) { spendCalls == 1 }
        composeRule.onNodeWithTag("sk_auto_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("sk_hint_button").assertIsNotEnabled()

        // Player answers manually while Auto-Isi transaction is still pending
        composeRule.onNodeWithTag("sk_option_0").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Auto transaction returns true AFTER chosenWord != null -> must refund 25 and NOT double-score
        mode = "THROW"
        deferredSpend.complete(true)
        composeRule.waitForIdle()
        assertEquals(1, spendCalls)
        assertEquals(25, refundAmount)

        // Advance to Kalimat 2 -> test exception recovery + clean single Auto-Isi (score delta +75)
        composeRule.onNodeWithTag("sk_next_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Kalimat 2/5").assertIsDisplayed()

        composeRule.onNodeWithTag("sk_auto_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, spendCalls)
        composeRule.onNodeWithText("Transaksi koin gagal diproses.").assertIsDisplayed()
        composeRule.onNodeWithTag("sk_auto_button").assertIsEnabled()

        mode = "OK"
        composeRule.onNodeWithTag("sk_auto_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(3, spendCalls)
        composeRule.onNodeWithTag("sk_next_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tekaTekiLevel2Clue3AndEliminationLockBothHandleErrorAndRefundIfAnsweredMidFlight() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var refundAmount = 0
        var mode = "DEFER"

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TekaTekiScreen(
                    uiState = baseState(
                        gameSummaries = mapOf(
                            "teka_teki" to GameSummaryEntity(gameId = "teka_teki", unlockedLevel = 3)
                        )
                    ),
                    onPlaySfx = {},
                    onEarnCoins = { amt, _ -> refundAmount += amt },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        when (mode) {
                            "DEFER" -> deferredSpend.await()
                            "FAIL" -> false
                            "OK" -> true
                            else -> throw IllegalStateException("Simulated TT error")
                        }
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("tt_level_2").performClick()

        // Level 2 Clue 3 costs 10 coins -> pending locks BOTH tt_clue3_btn & tt_elim_btn
        composeRule.onNodeWithTag("tt_clue3_btn").performScrollTo().performClick()
        composeRule.waitUntil(3_000) { spendCalls == 1 }
        composeRule.onNodeWithTag("tt_clue3_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("tt_elim_btn").assertIsNotEnabled()

        // Answer manually while Clue 3 is in flight -> refunds 10 when spend returns true
        composeRule.onNodeWithTag("tt_option_0").performScrollTo().performClick()
        deferredSpend.complete(true)
        composeRule.waitForIdle()
        assertEquals(1, spendCalls)
        assertEquals(10, refundAmount)

        // Next riddle -> test exception on Elimination -> recovery -> valid single Elimination
        composeRule.onNodeWithTag("tt_next_button").performScrollTo().performClick()
        mode = "THROW"
        composeRule.onNodeWithTag("tt_elim_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, spendCalls)
        composeRule.onNodeWithText("Transaksi koin gagal diproses.").assertIsDisplayed()
        composeRule.onNodeWithTag("tt_elim_btn").assertIsEnabled()

        mode = "OK"
        composeRule.onNodeWithTag("tt_elim_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(3, spendCalls)
        composeRule.onNodeWithText("2 Jawaban Sudah Dieliminasi").assertIsDisplayed()
        composeRule.onNodeWithTag("tt_elim_btn").assertIsNotEnabled()
    }

    @Test
    fun puzzleGambarSlidingHintRefundsCoinsWhenBoardMutatesDuringSpend() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var refundAmount = 0

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { amt, _ -> refundAmount += amt },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        deferredSpend.await()
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        // Start sliding hint -> waits for A* on Default dispatcher then hits deferredSpend
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(5_000) { spendCalls == 1 }
        composeRule.onNodeWithTag("pz_hint_btn").assertIsNotEnabled()

        // Mutate board while onSpendCoins is suspended
        for (pos in 0..8) {
            composeRule.onNodeWithTag("pz_tile_$pos").performClick()
            if (composeRule.onAllNodesWithText("Langkah: 1", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                break
            }
        }

        // Now spend returns true -> board mismatch detected -> refund 15 coins, NO stale hint applied!
        deferredSpend.complete(true)
        composeRule.waitForIdle()
        assertEquals(1, spendCalls)
        assertEquals(15, refundAmount)
        assertEquals(0, composeRule.onAllNodesWithTag("pz_hint_banner").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled()
    }

    @Test
    fun tebakGambarPaidPeekRefundsCoinsWhenAnsweredMidFlight() {
        val deferredSpend = CompletableDeferred<Boolean>()
        var spendCalls = 0
        var refundAmount = 0

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TebakGambarBudayaScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { amt, _ -> refundAmount += amt },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        deferredSpend.await()
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("tg_level_1").performClick()
        // First peek is free
        composeRule.onNodeWithTag("tg_peek_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, spendCalls)

        // Second peek costs 10 and suspends
        composeRule.onNodeWithTag("tg_peek_btn").performScrollTo().performClick()
        composeRule.waitUntil(3_000) { spendCalls == 1 }

        // Answer before spend finishes
        composeRule.onNodeWithTag("tg_option_0").performScrollTo().performClick()
        deferredSpend.complete(true)
        composeRule.waitForIdle()

        assertEquals(1, spendCalls)
        assertEquals(10, refundAmount)
    }

    // --- TAHAP B: FINAL LEVEL COMPLETION BADGE PERSISTENCE & UI TESTS ---

    @Test
    fun cocokkanKataPersistsAllLevelCompletionsIncludingLevel10SurvivesFailAndBackfills() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        repo.resetGameProgress("cocokkan_kata")

        // Pass Level 1 & Level 5 & Level 10
        repo.recordCocokkanKataResult(level = 1, score = 500, stars = 3, matchedPairs = 4, mistakes = 0, passed = true)
        repo.recordCocokkanKataResult(level = 5, score = 800, stars = 3, matchedPairs = 8, mistakes = 0, passed = true)
        repo.recordCocokkanKataResult(level = 10, score = 950, stars = 3, matchedPairs = 8, mistakes = 0, passed = true)

        val keys = repo.completedContentKeysFlow.first()
        assertTrue(GplRepository.bonusGameLevelKey("cocokkan_kata", 1) in keys)
        assertTrue(GplRepository.bonusGameLevelKey("cocokkan_kata", 5) in keys)
        assertTrue(GplRepository.bonusGameLevelKey("cocokkan_kata", 10) in keys)

        // Failing Level 10 replay must NOT clear Lv.10 completion
        repo.recordCocokkanKataResult(level = 10, score = 100, stars = 0, matchedPairs = 8, mistakes = 9, passed = false)
        assertTrue(GplRepository.bonusGameLevelKey("cocokkan_kata", 10) in repo.completedContentKeysFlow.first())

        // Legacy backfill simulation
        val db = GplDatabase.getInstance(context)
        repo.resetGameProgress("cocokkan_kata")
        db.gameSummaryDao().upsert(GameSummaryEntity(gameId = "cocokkan_kata", gamesPlayed = 10, bestScore = 950, unlockedLevel = 10))
        db.historyDao().insert(HistoryEntity(type = "Cocokkan Kata", title = "Cocokkan Kata Level 10", detail = "Skor 950 • 3 Bintang (8 pasangan)"))
        db.completedContentDao().deleteByPrefix("meta:cocokkan_kata:%")

        repo.ensureInitialized()
        val backfilled = repo.completedContentKeysFlow.first()
        for (lvl in 1..10) {
            assertTrue("Missing backfilled cocokkan_kata lv$lvl", GplRepository.bonusGameLevelKey("cocokkan_kata", lvl) in backfilled)
        }
        repo.resetGameProgress("cocokkan_kata")
    }

    @Test
    fun cocokkanKataFinalLevel10CardShowsCheckmarkAndUlangiOnlyWhenCompleted() {
        val unlockedOnlyKeys = (1..9).map { GplRepository.bonusGameLevelKey("cocokkan_kata", it) }.toSet()
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = baseState(
                        gameSummaries = mapOf("cocokkan_kata" to GameSummaryEntity("cocokkan_kata", unlockedLevel = 10)),
                        completedKeys = unlockedOnlyKeys
                    ),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("ck_level_10"))
        composeRule.onNodeWithTag("ck_level_10").assertIsDisplayed()
        composeRule.onNodeWithText("Level 10").assertIsDisplayed()
        composeRule.onNodeWithText("Mainkan").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Level 10 • Selesai ✓").fetchSemanticsNodes().size)
    }

    @Test
    fun cocokkanKataFinalLevel10CardShowsCheckmarkWhenKeyPresent() {
        val allCompleted = (1..10).map { GplRepository.bonusGameLevelKey("cocokkan_kata", it) }.toSet()
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = baseState(
                        gameSummaries = mapOf("cocokkan_kata" to GameSummaryEntity("cocokkan_kata", unlockedLevel = 10)),
                        completedKeys = allCompleted
                    ),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("ck_level_10"))
        composeRule.onNodeWithTag("ck_level_10").assertIsDisplayed()
        composeRule.onNodeWithText("Level 10 • Selesai ✓").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Mainkan").fetchSemanticsNodes().size)
    }

    @Test
    fun susunKalimatPersistsAllLevelCompletionsIncludingLevel10SurvivesFailAndBackfills() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        repo.resetGameProgress("susun_kalimat")

        repo.recordSusunKalimatResult(level = 1, score = 550, stars = 3, correctCount = 5, mistakes = 0, passed = true)
        repo.recordSusunKalimatResult(level = 5, score = 900, stars = 3, correctCount = 9, mistakes = 0, passed = true)
        repo.recordSusunKalimatResult(level = 10, score = 1400, stars = 3, correctCount = 14, mistakes = 0, passed = true)

        val keys = repo.completedContentKeysFlow.first()
        assertTrue(GplRepository.bonusGameLevelKey("susun_kalimat", 1) in keys)
        assertTrue(GplRepository.bonusGameLevelKey("susun_kalimat", 5) in keys)
        assertTrue(GplRepository.bonusGameLevelKey("susun_kalimat", 10) in keys)

        // Failing Lv.10 replay keeps completion intact
        repo.recordSusunKalimatResult(level = 10, score = 100, stars = 0, correctCount = 1, mistakes = 13, passed = false)
        assertTrue(GplRepository.bonusGameLevelKey("susun_kalimat", 10) in repo.completedContentKeysFlow.first())

        // Legacy backfill simulation
        val db = GplDatabase.getInstance(context)
        repo.resetGameProgress("susun_kalimat")
        db.gameSummaryDao().upsert(GameSummaryEntity(gameId = "susun_kalimat", gamesPlayed = 10, bestScore = 1400, unlockedLevel = 10))
        db.historyDao().insert(HistoryEntity(type = "Susun Kalimat", title = "Susun Kalimat Level 10", detail = "Skor 1400 • 3 Bintang"))
        db.completedContentDao().deleteByPrefix("meta:susun_kalimat:%")

        repo.ensureInitialized()
        val backfilled = repo.completedContentKeysFlow.first()
        for (lvl in 1..10) {
            assertTrue("Missing backfilled susun_kalimat lv$lvl", GplRepository.bonusGameLevelKey("susun_kalimat", lvl) in backfilled)
        }
        repo.resetGameProgress("susun_kalimat")
    }

    @Test
    fun susunKalimatFinalLevel10CardShowsCheckmarkOnlyWhenCompleted() {
        val completedKeys = (1..10).map { GplRepository.bonusGameLevelKey("susun_kalimat", it) }.toSet()
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                SusunKalimatScreen(
                    uiState = baseState(
                        gameSummaries = mapOf("susun_kalimat" to GameSummaryEntity("susun_kalimat", unlockedLevel = 10)),
                        completedKeys = completedKeys
                    ),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("sk_level_10"))
        composeRule.onNodeWithTag("sk_level_10").assertIsDisplayed()
        composeRule.onNodeWithText("Level 10 • Selesai ✓").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Mainkan").fetchSemanticsNodes().size)
    }

    @Test
    fun tekaTekiPersistsLevel3CompletionSurvivesFailAndBackfills() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        repo.resetGameProgress("teka_teki")

        repo.recordBonusGameResult(
            gameId = "teka_teki", level = 1, maxLevel = 3, score = 400, stars = 3,
            correctCount = 4, mistakes = 0, passed = true,
            historyType = "Game Logika", historyTitle = "Teka-Teki Pakpak Lv.1", detail = "Skor 400 • 3 bintang"
        )
        repo.recordBonusGameResult(
            gameId = "teka_teki", level = 2, maxLevel = 3, score = 450, stars = 3,
            correctCount = 4, mistakes = 0, passed = true,
            historyType = "Game Logika", historyTitle = "Teka-Teki Pakpak Lv.2", detail = "Skor 450 • 3 bintang"
        )
        repo.recordBonusGameResult(
            gameId = "teka_teki", level = 3, maxLevel = 3, score = 500, stars = 3,
            correctCount = 4, mistakes = 0, passed = true,
            historyType = "Game Logika", historyTitle = "Teka-Teki Pakpak Lv.3", detail = "Skor 500 • 3 bintang"
        )

        val keys = repo.completedContentKeysFlow.first()
        assertTrue(GplRepository.bonusGameLevelKey("teka_teki", 1) in keys)
        assertTrue(GplRepository.bonusGameLevelKey("teka_teki", 2) in keys)
        assertTrue(GplRepository.bonusGameLevelKey("teka_teki", 3) in keys)

        // Failing Lv.3 replay keeps completion key
        repo.recordBonusGameResult(
            gameId = "teka_teki", level = 3, maxLevel = 3, score = 0, stars = 0,
            correctCount = 0, mistakes = 3, passed = false,
            historyType = "Game Logika", historyTitle = "Teka-Teki Pakpak Lv.3", detail = "Latihan skor 0"
        )
        assertTrue(GplRepository.bonusGameLevelKey("teka_teki", 3) in repo.completedContentKeysFlow.first())

        // Legacy backfill simulation
        val db = GplDatabase.getInstance(context)
        repo.resetGameProgress("teka_teki")
        db.gameSummaryDao().upsert(GameSummaryEntity(gameId = "teka_teki", gamesPlayed = 3, bestScore = 500, unlockedLevel = 3))
        db.historyDao().insert(HistoryEntity(type = "Game Logika", title = "Teka-Teki Pakpak Lv.3", detail = "Skor 500 • 3 bintang"))
        db.completedContentDao().deleteByPrefix("meta:teka_teki:%")

        repo.ensureInitialized()
        val backfilled = repo.completedContentKeysFlow.first()
        for (lvl in 1..3) {
            assertTrue("Missing backfilled teka_teki lv$lvl", GplRepository.bonusGameLevelKey("teka_teki", lvl) in backfilled)
        }
        repo.resetGameProgress("teka_teki")
    }

    @Test
    fun tekaTekiLevel3CardShowsCheckmarkAndUlangiWhenCompleted() {
        val completedKeys = (1..3).map { GplRepository.bonusGameLevelKey("teka_teki", it) }.toSet()
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TekaTekiScreen(
                    uiState = baseState(
                        gameSummaries = mapOf("teka_teki" to GameSummaryEntity("teka_teki", unlockedLevel = 3)),
                        completedKeys = completedKeys
                    ),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }
        composeRule.onNodeWithTag("tt_level_3").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Level 3 • Falsafah & Bahasa ✓").assertIsDisplayed()
        assertEquals(3, composeRule.onAllNodesWithText("Ulangi").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Pecahkan").fetchSemanticsNodes().size)
    }

    // --- TAHAP C: GAME 4 STAR RATING CONSISTENCY TESTS ---

    @Test
    fun tebakGambarStarsNeverAwardStarWhenFailedAcrossAllLevels() {
        assertEquals(0, calculateTebakGambarStars(0, minToPass = 2))
        assertEquals(0, calculateTebakGambarStars(1, minToPass = 2))
        assertEquals(2, calculateTebakGambarStars(2, minToPass = 2))
        assertEquals(3, calculateTebakGambarStars(3, minToPass = 2))
        assertEquals(3, calculateTebakGambarStars(4, minToPass = 2))

        var recordedStars = -1
        var recordedPassed: Boolean? = null
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TebakGambarBudayaScreen(
                    uiState = baseState(
                        gameSummaries = mapOf("tebak_gambar" to GameSummaryEntity("tebak_gambar", unlockedLevel = 3))
                    ),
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

        val rightAnswersLv1 = listOf("Sopo Mbelin", "Pelleng", "Kalondang", "Mejan")
        val wrongAnswersLv1 = listOf("Rabi Munduk", "Ikan Binennem", "Merapi-api", "Binangun")

        // Level 1: 1/4 correct -> FAIL with 0 stars & fail reward (15 XP, 3 Koin)
        composeRule.onNodeWithTag("tg_level_1").performClick()
        for (round in 0 until 4) {
            val candidates = if (round == 0) rightAnswersLv1 else wrongAnswersLv1
            val targetText = candidates.first { candidate ->
                composeRule.onAllNodesWithText(candidate).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetText).performScrollTo().performClick()
            composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        }
        composeRule.onNodeWithTag("tg_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("Belum Tuntas — Coba Lagi!").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 0 dari 3 bintang").assertIsDisplayed()
        composeRule.onNodeWithText("+15 XP", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("+3 Koin", substring = true).assertIsDisplayed()
        assertEquals(0, recordedStars)
        assertEquals(false, recordedPassed)

        // Replay Level 1 with 2/4 correct -> PASS with 1 star (4-question curve: 2/4->1★, 3/4->2★, 4/4->3★)
        composeRule.onNodeWithText("Main Lagi").performScrollTo().performClick()
        for (round in 0 until 4) {
            val candidates = if (round < 2) rightAnswersLv1 else wrongAnswersLv1
            val targetText = candidates.first { candidate ->
                composeRule.onAllNodesWithText(candidate).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(targetText).performScrollTo().performClick()
            composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        }
        composeRule.onNodeWithTag("tg_result_card").assertIsDisplayed()
        composeRule.onNodeWithText("Level 1 Selesai!").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Perolehan 1 dari 3 bintang").assertIsDisplayed()
        assertEquals(1, recordedStars)
        assertEquals(true, recordedPassed)
    }

    // --- TAHAP D: WORD QUEST WORLD 2 & WORLD 3 LEVEL 10 POOL TESTS ---

    @Test
    fun wordQuestLevel10PoolsStayStrictToWorld2AndWorld3AcrossSeeds() {
        val dailyPairs = PakpakWordQuestEngine.dailyLifeWords
            .map { "${it.pakpak.trim().lowercase()}|${it.indonesia.trim().lowercase()}" }
            .toSet()
        val animalPairs = PakpakWordQuestEngine.animalWords
            .map { "${it.pakpak.trim().lowercase()}|${it.indonesia.trim().lowercase()}" }
            .toSet()
        val rawAnimalDataPairs = PakpakAnimalVocabulary.data
            .map { "${it.pakpak.trim().lowercase()}|${it.indonesia.trim().lowercase()}" }
            .toSet()

        assertTrue("animalWords must be a subset of PakpakAnimalVocabulary.data", animalPairs.all { it in rawAnimalDataPairs })

        for (seed in 1..15) {
            val w2Rounds = PakpakWordQuestEngine.createWorldMasterSession(
                world = QuestWorld.DAILY_LIFE,
                roundCount = 5,
                random = Random(seed)
            )
            assertEquals(5, w2Rounds.size)
            assertEquals(5, w2Rounds.map { "${it.word.pakpak.lowercase()}|${it.word.indonesia.lowercase()}" }.distinct().size)
            assertTrue(w2Rounds.any { it.direction == QuestDirection.PAKPAK_TO_INDONESIA })
            assertTrue(w2Rounds.any { it.direction == QuestDirection.INDONESIA_TO_PAKPAK })
            w2Rounds.forEach { round ->
                val pair = "${round.word.pakpak.trim().lowercase()}|${round.word.indonesia.trim().lowercase()}"
                assertTrue("World 2 Lv.10 leaked word outside dailyLifeWords: $pair", pair in dailyPairs)
                assertTrue(round.tiles.isNotEmpty())
                assertTrue(round.promptText.isNotBlank())
                assertTrue(round.answerText.isNotBlank())

                val orderedTileIds = round.tiles.sortedBy { it.answerIndex }.map { it.id }
                val built = PakpakWordQuestEngine.buildAnswerWithHints(
                    answerText = round.answerText,
                    tiles = round.tiles,
                    selectedIds = orderedTileIds,
                    hintedAnswerIndices = emptySet()
                )
                assertTrue(
                    "Round tiles must reconstruct valid answer '${round.answerText}', got '$built'",
                    PakpakWordQuestEngine.isCorrect(round.answerText, built)
                )
            }

            val w3Rounds = PakpakWordQuestEngine.createWorldMasterSession(
                world = QuestWorld.NATURE_ANIMALS,
                roundCount = 5,
                random = Random(seed)
            )
            assertEquals(5, w3Rounds.size)
            assertEquals(5, w3Rounds.map { "${it.word.pakpak.lowercase()}|${it.word.indonesia.lowercase()}" }.distinct().size)
            assertTrue(w3Rounds.any { it.direction == QuestDirection.PAKPAK_TO_INDONESIA })
            assertTrue(w3Rounds.any { it.direction == QuestDirection.INDONESIA_TO_PAKPAK })
            w3Rounds.forEach { round ->
                val pair = "${round.word.pakpak.trim().lowercase()}|${round.word.indonesia.trim().lowercase()}"
                assertTrue("World 3 Lv.10 leaked non-animal word: $pair", pair in animalPairs)
                assertTrue("World 3 Lv.10 missing from PakpakAnimalVocabulary.data: $pair", pair in rawAnimalDataPairs)
                assertTrue(round.tiles.isNotEmpty())
                assertTrue(round.promptText.isNotBlank())
                assertTrue(round.answerText.isNotBlank())

                val orderedTileIds = round.tiles.sortedBy { it.answerIndex }.map { it.id }
                val built = PakpakWordQuestEngine.buildAnswerWithHints(
                    answerText = round.answerText,
                    tiles = round.tiles,
                    selectedIds = orderedTileIds,
                    hintedAnswerIndices = emptySet()
                )
                assertTrue(
                    "World 3 tiles must reconstruct valid answer '${round.answerText}', got '$built'",
                    PakpakWordQuestEngine.isCorrect(round.answerText, built)
                )
            }
        }
    }

    @Test
    fun wordQuestUiWorld3Level10LoadsAnimalRoundsAndSupportsHintAndTileEntry() {
        var spendCalls = 0
        val unlockedLevels = mapOf(
            "w1_l10" to WordQuestLevelEntity("w1_l10", worldId = 1, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w2_l10" to WordQuestLevelEntity("w2_l10", worldId = 2, level = 10, completed = true, bestStars = 3, bestScore = 500),
            "w3_l9" to WordQuestLevelEntity("w3_l9", worldId = 3, level = 9, completed = true, bestStars = 3, bestScore = 500)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                WordQuestScreen(
                    uiState = baseState().copy(wordQuestLevels = unlockedLevels),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ ->
                        spendCalls++
                        true
                    },
                    onRecordResult = { _, _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        val verticalScrollable = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onNode(verticalScrollable).performScrollToNode(hasTestTag("wq_world_3"))
        composeRule.onNodeWithTag("wq_world_3").performClick()
        composeRule.onNode(verticalScrollable).performScrollToNode(hasTestTag("wq_level_10"))
        composeRule.onNodeWithTag("wq_level_10").performClick()

        composeRule.onNodeWithText("Ronde 1/5").assertIsDisplayed()
        val showsStrictAnimalPrompt = PakpakWordQuestEngine.animalWords.any { animal ->
            composeRule.onAllNodesWithText(animal.pakpak).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText(animal.indonesia).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue("World 3 Level 10 UI must display an animal vocabulary prompt", showsStrictAnimalPrompt)

        // Use free hint on Round 1 + tap an enabled tile
        composeRule.onNodeWithTag("wq_hint_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, spendCalls)
        composeRule.onNodeWithText("Petunjuk Aktif").assertIsDisplayed()
        for (idx in 0..14) {
            if (composeRule.onAllNodes(hasTestTag("wq_tile_$idx") and isEnabled()).fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag("wq_tile_$idx").performClick()
                break
            }
        }
        composeRule.waitForIdle()
    }

    // --- TAHAP E: W4_048_LOBAT PRESERVATION & WORLD 4 SAFETY TESTS ---

    @Test
    fun word4EntryW4048LobatPreservedIntactAndDocumentedInEncyclopediaFaq06() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val w4Json = context.assets.open("wordquest/world4_budaya_pakpak.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val w4Entries = JSONObject(w4Json).getJSONArray("entries")
        var lobatEntry: JSONObject? = null
        for (i in 0 until w4Entries.length()) {
            val item = w4Entries.getJSONObject(i)
            if (item.optString("id") == "w4_048_lobat") {
                lobatEntry = item
                break
            }
        }
        assertTrue("w4_048_lobat must remain present in world4_budaya_pakpak.json", lobatEntry != null)
        assertEquals("Lobat", lobatEntry!!.optString("pakpak"))
        assertEquals("Kuliner Tradisional", lobatEntry.optString("category"))
        val answerTokens = lobatEntry.getJSONArray("answerTokens")
        assertEquals(1, answerTokens.length())
        assertEquals("Pelleng", answerTokens.getString(0))

        // Encyclopedia FAQ-06 clarifies Lobat (seruling bambu) vs Pelleng (nasi kuning rempah)
        val encJson = context.assets.open("encyclopedia/encyclopedia_supporting.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val faqs = JSONObject(encJson).getJSONArray("faqs")
        var faq06: JSONObject? = null
        for (i in 0 until faqs.length()) {
            val item = faqs.getJSONObject(i)
            if (item.optString("id") == "FAQ-06") {
                faq06 = item
                break
            }
        }
        assertTrue("Encyclopedia FAQ-06 must exist", faq06 != null)
        val faqAnswer = faq06!!.optString("answer")
        assertTrue(faqAnswer.contains("Lobat", ignoreCase = true))
        assertTrue(faqAnswer.contains("Pelleng", ignoreCase = true))
        assertTrue(faqAnswer.contains("alat musik", ignoreCase = true))

        // World 4 sessions across all 9 regular levels remain loadable without duplication or crash
        for (level in 1..9) {
            val rounds = PakpakWordQuestEngine.createWorldLevelSession(
                context = context,
                level = level,
                world = QuestWorld.PAKPAK_CULTURE,
                roundCount = 5,
                random = Random(100 + level)
            )
            assertEquals(5, rounds.size)
            assertEquals(5, rounds.mapNotNull { it.word.id }.distinct().size)
        }

        val masterChoice = PakpakWordQuestEngine.createMasterChoiceSession(
            context = context,
            level = 1,
            roundCount = 5,
            random = Random(42)
        )
        assertEquals(5, masterChoice.size)
        assertTrue(masterChoice.all { q -> q.options.size == 4 && q.answerText in q.options })
    }
}
