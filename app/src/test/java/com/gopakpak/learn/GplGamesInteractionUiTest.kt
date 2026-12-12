package com.gopakpak.learn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplGamesInteractionUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun launchShell(
        unlockedBonusGames: Set<String> = setOf("tebak_gambar", "puzzle_gambar", "teka_teki"),
        gameSummaries: Map<String, GameSummaryEntity> = emptyMap(),
        onSpendCoinsSpy: (Int, String) -> Boolean = { _, _ -> true }
    ) {
        val state = GplUiState(
            profile = LearnerProfileEntity(
                displayName = "Pemain Uji",
                xp = 320,
                coins = 200,
                streakDays = 5
            ),
            settings = UserSettingsEntity(darkMode = false, soundEnabled = true),
            learnedCount = 20,
            unlockedBonusGames = unlockedBonusGames,
            gameSummaries = gameSummaries
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                GplAppShell(
                    uiState = state,
                    onPlaySfx = {},
                    onToggleSound = {},
                    onSetDarkMode = {},
                    onSetBgmEnabled = {},
                    onSetSfxVolume = {},
                    onSetBgmVolume = {},
                    onSetFontScalePreset = {},
                    onSetRemindersEnabled = {},
                    onUpdateIdentity = { _, _ -> },
                    onToggleLessonCompleted = { _, _ -> },
                    onMarkWordLearned = { _, _ -> },
                    onToggleFavorite = { _, _, _, _ -> },
                    onLogActivity = { _, _, _, _, _ -> },
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = onSpendCoinsSpy,
                    onRecordWordQuestResult = { _, _, _, _, _, _, _ -> },
                    onRecordCocokkanKataResult = { _, _, _, _, _, _ -> },
                    onRecordSusunKalimatResult = { _, _, _, _, _, _ -> },
                    onUnlockBonusGame = { _, _ -> },
                    onRecordBonusGameResult = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onRecordQuizSession = { _, _, _, _ -> },
                    onClearHistory = {},
                    onClearCoinTransactions = {},
                    onResetGameProgress = {}
                )
            }
        }
    }

    @Test
    fun wordQuestTileTapCheckAndNextRoundFlow() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_wordquest").performScrollTo().performClick()

        // Verify tabs and enter World 1 -> Level 1
        composeRule.onNodeWithTag("wq_tab_stats").performClick()
        composeRule.onNodeWithText("Ringkasan Sesi Susun Kata").assertIsDisplayed()
        composeRule.onNodeWithTag("wq_tab_map").performClick()

        composeRule.onNodeWithTag("wq_world_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_level_1").performClick()

        // Tap letter tiles and check answer
        composeRule.onNodeWithText("Ronde 1/5").assertIsDisplayed()
        composeRule.onNodeWithTag("wq_tile_0").performClick()
        composeRule.onNodeWithTag("wq_tile_1").performClick()
        composeRule.onNodeWithTag("wq_check_btn").performScrollTo().performClick()

        composeRule.onNodeWithTag("wq_feedback_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("wq_next_btn").performScrollTo().performClick()
        composeRule.onNodeWithText("Ronde 2/5").assertIsDisplayed()
    }

    @Test
    fun cocokkanKataPreviewCountdownAndTileSelectionFlow() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_cocokkan").performScrollTo().performClick()

        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.onNodeWithText("Cocokkan Kata • Level 1").assertIsDisplayed()

        // Advance virtual time past 3-second memory preview
        composeRule.mainClock.advanceTimeBy(3500)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ck_left_0").performScrollTo().performClick()
        composeRule.onNodeWithText("ketuk padanan Indonesianya", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ck_right_0").performScrollTo().performClick()
    }

    @Test
    fun susunKalimatOptionSelectionAndNextRoundFlow() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_susunkalimat").performScrollTo().performClick()

        composeRule.onNodeWithTag("sk_level_1").performClick()
        composeRule.onNodeWithText("Kalimat 1/5").assertIsDisplayed()

        composeRule.onNodeWithTag("sk_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("sk_feedback_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sk_next_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Kalimat 2/5").assertIsDisplayed()
    }

    @Test
    fun unlockedBonusGameTebakGambarBudayaInteractionFlow() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_tebakgambar").performScrollTo().performClick()

        composeRule.onNodeWithTag("tg_level_1").performClick()
        composeRule.onNodeWithText("Gambar 1/4").assertIsDisplayed()

        composeRule.onNodeWithTag("tg_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("tg_next_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Gambar 2/4").assertIsDisplayed()
    }

    @Test
    fun unlockedBonusGamePuzzleGambarInteractionFlow() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_puzzlegambar").performScrollTo().performClick()

        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.onNodeWithTag("pz_board").assertIsDisplayed()

        // Toggle number helper & open reference preview dialog
        composeRule.onNodeWithTag("pz_toggle_numbers").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_preview_btn").performScrollTo().performClick()
        composeRule.onNodeWithText("Contoh: Sopo Mbelin", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Tutup").performClick()

        composeRule.onNodeWithText("Langkah: 0", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        // Click board positions until 1 valid neighbor moves into the empty slot (Langkah: 1)
        for (pos in 0..8) {
            composeRule.onNodeWithTag("pz_tile_$pos").performClick()
            val movedOnce = composeRule.onAllNodesWithText("Langkah: 1", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (movedOnce) break
        }
        composeRule.onNodeWithText("Langkah: 1", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun unlockedBonusGameTekaTekiInteractionFlow() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_tekateki").performScrollTo().performClick()

        composeRule.onNodeWithTag("tt_level_1").performClick()
        composeRule.onNodeWithText("Teka-Teki 1/4", substring = true).assertIsDisplayed()

        // Reveal clue 2 and pick an answer option
        if (composeRule.onAllNodesWithTag("tt_clue2_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("tt_clue2_btn").performScrollTo().performClick()
            composeRule.onNodeWithText("Petunjuk 2").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("tt_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("tt_next_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Teka-Teki 2/4", substring = true).assertIsDisplayed()
    }

    @Test
    fun puzzleGambarStagesSixThroughTenAreAccessibleWhenUnlocked() {
        launchShell(
            gameSummaries = mapOf(
                "puzzle_gambar" to GameSummaryEntity(
                    gameId = "puzzle_gambar",
                    unlockedLevel = 10
                )
            )
        )
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_puzzlegambar").performScrollTo().performClick()

        composeRule.onNodeWithTag("pz_level_list").performScrollToIndex(10)
        composeRule.onNodeWithTag("pz_level_10").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Puzzle 10: Runggu Pakpak").assertIsDisplayed()
    }

    @Test
    fun topAppBarBackRespectsNestedLevelBackHandlerBeforePoppingGame() {
        launchShell()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_cocokkan").performScrollTo().performClick()
        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.onNodeWithText("Cocokkan Kata • Level 1").assertIsDisplayed()

        // First TopAppBar back must return to level list inside Cocokkan Kata
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ck_level_1").assertIsDisplayed()

        // Second TopAppBar back returns cleanly to Pusat Permainan
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pusat Permainan").assertIsDisplayed()
    }

    @Test
    fun cocokkanKataDeselectAndSingleUseHintWorkWithoutDuplicateSpend() {
        var spendCount = 0
        launchShell(
            onSpendCoinsSpy = { _, _ ->
                spendCount++
                true
            }
        )
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_cocokkan").performScrollTo().performClick()
        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.onNodeWithText("Cocokkan Kata • Level 1").assertIsDisplayed()

        repeat(4) {
            composeRule.mainClock.advanceTimeBy(1100)
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText("Ketuk kata Pakpak di kiri", substring = true).assertIsDisplayed()

        // Select and deselect left tile
        composeRule.onNodeWithTag("ck_left_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ketuk padanan Indonesianya", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("ck_left_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ketuk kata Pakpak di kiri", substring = true).assertIsDisplayed()

        // Hint can only be activated once until matched
        composeRule.onNodeWithTag("ck_hint_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("ck_hint_button").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun susunKalimatAndWordQuestHintButtonsEnforceSingleUsePerRound() {
        var spendCount = 0
        launchShell(
            onSpendCoinsSpy = { _, _ ->
                spendCount++
                true
            }
        )
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_susunkalimat").performScrollTo().performClick()
        composeRule.onNodeWithTag("sk_level_1").performClick()

        composeRule.onNodeWithTag("sk_hint_button").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("sk_hint_button")
            .assertTextContains("Hint Terpakai")
            .assertIsNotEnabled()

        // Back out to GameHub -> WordQuest hint 1x guard
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("game_play_wordquest").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_world_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_level_1").performClick()

        composeRule.onNodeWithTag("wq_hint_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wq_hint_btn")
            .assertTextContains("Petunjuk Aktif")
            .assertIsNotEnabled()
    }

    @Test
    fun tebakGambarBudayaDisplaysDynamicLevelCountsAndEnforcesSingleFiftyFifty() {
        var spendCount = 0
        launchShell(
            gameSummaries = mapOf(
                "tebak_gambar" to GameSummaryEntity(gameId = "tebak_gambar", unlockedLevel = 3)
            ),
            onSpendCoinsSpy = { _, _ ->
                spendCount++
                true
            }
        )
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_tebakgambar").performScrollTo().performClick()

        composeRule.onNodeWithText("4 Soal Gambar Misteri + Fakta Budaya").assertIsDisplayed()
        composeRule.onNodeWithText("3 Soal Gambar Misteri + Fakta Budaya", substring = false)
            .let { /* At least one 3-question level exists */ }
        assertEquals(2, composeRule.onAllNodesWithText("3 Soal Gambar Misteri + Fakta Budaya").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("tg_level_1").performClick()
        composeRule.onNodeWithTag("tg_fifty_fifty_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("tg_fifty_fifty_btn")
            .assertTextContains("50:50 Terpakai")
            .assertIsNotEnabled()
    }

    @Test
    fun puzzleGambarDisablesRepeatedHintUntilTileMovedAndShowsRewardedCoinsButton() {
        var spendCount = 0
        launchShell(
            onSpendCoinsSpy = { _, _ ->
                spendCount++
                true
            }
        )
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_puzzlegambar").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_level_1").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            spendCount == 1 &&
                composeRule.onAllNodesWithText("Langkah Sudah Disorot").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("pz_hint_btn")
            .performScrollTo()
            .assertTextContains("Langkah Sudah Disorot")
            .assertIsNotEnabled()

        // Make 1 valid tile move -> hint button re-enables
        for (pos in 0..8) {
            composeRule.onNodeWithTag("pz_tile_$pos").performClick()
            if (composeRule.onAllNodesWithText("Langkah: 1", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                break
            }
        }
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("rewarded_ad_coins_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tekaTekiLevel1LabelsFreeClue3AndEnforcesSingleElimination() {
        var spendCount = 0
        launchShell(
            onSpendCoinsSpy = { _, _ ->
                spendCount++
                true
            }
        )
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_tekateki").performScrollTo().performClick()
        composeRule.onNodeWithTag("tt_level_1").performClick()

        composeRule.onNodeWithTag("tt_clue3_btn")
            .performScrollTo()
            .assertTextContains("Petunjuk 3 (Gratis)")

        composeRule.onNodeWithTag("tt_elim_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("tt_elim_btn")
            .assertTextContains("2 Jawaban Sudah Dieliminasi")
            .assertIsNotEnabled()
    }
}
