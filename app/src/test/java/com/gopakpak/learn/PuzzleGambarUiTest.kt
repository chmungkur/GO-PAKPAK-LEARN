package com.gopakpak.learn

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w320dp-h640dp")
class PuzzleGambarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun puzzlePakpakSupportsGrid5x5AndHintBannerOnCompactScreenWithLargeFont() {
        var spendCount = 0
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pakpak", coins = 120),
            settings = UserSettingsEntity(fontScalePreset = 2, soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false, fontScalePreset = 2) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ ->
                        spendCount++
                        true
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        // Select 5x5 difficulty preset
        composeRule.onNodeWithTag("pz_grid_5").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_level_1").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_tile_24").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sliding Puzzle 5×5 • Langkah: 0 • Waktu: 0s").assertIsDisplayed()

        // Activate hint -> spends once, shows direction banner + arrow
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            spendCount == 1 &&
                composeRule.onAllNodesWithTag("pz_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("pz_hint_btn")
            .performScrollTo()
            .assertTextContains("Langkah Sudah Disorot")
            .assertIsNotEnabled()
        composeRule.onNodeWithTag("pz_board").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pz_hint_arrow", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun puzzlePakpakDoesNotGrantHintOrBreakWhenInsufficientCoins() {
        var spendAttempts = 0
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Hemat", coins = 5),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ ->
                        spendAttempts++
                        false
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Koin tidak cukup (butuh 15 koin).").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, spendAttempts)
        assertEquals(0, composeRule.onAllNodesWithTag("pz_hint_arrow").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled()
    }

    @Test
    fun puzzlePakpakClassicJigsawModeUsesSeparatedBoardAndSupportsHintAndPlacement() {
        var spendCount = 0
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Jigsaw", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ ->
                        spendCount++
                        true
                    },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("pz_mode_jigsaw").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_level_1").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("jg_board").assertIsDisplayed()
        // Sliding puzzle board must NOT be rendered in Jigsaw mode
        assertEquals(0, composeRule.onAllNodesWithTag("pz_board").fetchSemanticsNodes().size)

        // Tap hint -> highlights piece and slot
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            spendCount == 1 &&
                composeRule.onAllNodesWithTag("jg_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, spendCount)

        // Read target slot from jg_hint_banner ("💡 Pasangkan kepingan #X ke kotak #Y!") and place it
        val bannerText = composeRule.onNodeWithTag("jg_hint_banner")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString { it.text }
        val match = Regex("kepingan #(\\d+) ke kotak #(\\d+)").find(bannerText)!!
        val hintedPieceNum = match.groupValues[1].toInt()
        val hintedSlotIdx = match.groupValues[2].toInt() - 1

        composeRule.onNodeWithTag("jg_board").performScrollTo()
        composeRule.onNodeWithTag("jg_slot_$hintedSlotIdx").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Baki Kepingan (8 tersisa)").performScrollTo().assertIsDisplayed()

        // Manual tray selection -> test wrong slot feedback, then correct slot placement
        val nextPieceId = if (hintedPieceNum - 1 == 0) 1 else 0
        val wrongSlotIdx = if (hintedSlotIdx == 8) 7 else 8
        composeRule.onNodeWithTag("jg_tray").performScrollTo().performScrollToNode(hasTestTag("jg_tray_piece_$nextPieceId"))
        composeRule.onNodeWithTag("jg_tray_piece_$nextPieceId").performClick()

        composeRule.onNodeWithTag("jg_board").performScrollTo()
        composeRule.onNodeWithTag("jg_slot_$wrongSlotIdx").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("belum cocok", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("jg_slot_$nextPieceId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Baki Kepingan (7 tersisa)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun puzzlePakpakMarksStageTenCompletedViaCompletedContentKeys() {
        val stage10Key = GplRepository.bonusGameLevelKey("puzzle_gambar", 10)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pakpak", coins = 50),
            gameSummaries = mapOf(
                "puzzle_gambar" to GameSummaryEntity(
                    gameId = "puzzle_gambar",
                    unlockedLevel = 10,
                    bestScore = 710
                )
            ),
            completedContentKeys = setOf(stage10Key),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("pz_level_list").performScrollToIndex(10)
        composeRule.onNodeWithTag("pz_level_10").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tahap 10: Runggu Pakpak ✓").assertIsDisplayed()
        composeRule.onNode(hasText("Ulangi") and hasAnyAncestor(hasTestTag("pz_level_10"))).assertIsDisplayed()
    }

    @Test
    fun puzzlePakpakEnforcesMinDimensionThreeAndSupportsRectangularGrid3x4() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pakpak", coins = 50),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("pz_grid_custom").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_custom_cols_dec").assertIsNotEnabled()
        composeRule.onNodeWithTag("pz_custom_rows_dec").assertIsNotEnabled()
        composeRule.onNodeWithTag("pz_custom_rows_inc").performClick()
        composeRule.onNodeWithTag("pz_custom_dim_apply").assertTextContains("Terapkan 3×4").performClick()

        composeRule.onNodeWithTag("pz_level_1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_tile_11").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, composeRule.onAllNodesWithTag("pz_tile_12").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Sliding Puzzle 3×4 • Langkah: 0 • Waktu: 0s").assertIsDisplayed()
    }

    @Test
    fun puzzlePakpakPromptsExitConfirmationOnlyAfterActiveMoves() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pakpak", coins = 50),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        // Start stage 1 -> 0 moves -> Tahap exits immediately
        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_exit_stage_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pz_level_list").assertIsDisplayed()

        // Re-enter stage 1 and make 1 valid move -> Tahap must ask confirmation
        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }
        for (pos in 0..8) {
            composeRule.onNodeWithTag("pz_tile_$pos").performClick()
            if (composeRule.onAllNodesWithText("Langkah: 1", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                break
            }
        }
        composeRule.onNodeWithText("Langkah: 1", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("pz_exit_stage_btn").performClick()
        composeRule.onNodeWithTag("pz_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("pz_exit_confirm_stay").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Langkah: 1", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("pz_exit_stage_btn").performClick()
        composeRule.onNodeWithTag("pz_exit_confirm_leave").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pz_level_list").assertIsDisplayed()
    }

    @Test
    fun jigsawReshuffleClearsActiveHintEvenBeforeAnyPieceIsPlaced() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Jigsaw", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("pz_mode_jigsaw").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_level_1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("jg_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }

        // Reshuffle with 0 slots filled must clear the stale hint banner and re-enable hint button
        composeRule.onNodeWithTag("pz_reshuffle_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("jg_hint_banner").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled()
    }

    @Test
    fun puzzlePakpakPausesTimerWhenLifecycleStopsAndResumesInForeground() {
        val fakeLifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val lifecycle: Lifecycle get() = registry
        }
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Timer", coins = 50),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides fakeLifecycleOwner) {
                GplAppTheme(darkTheme = false) {
                    PuzzleGambarScreen(
                        uiState = state,
                        onPlaySfx = {},
                        onSpendCoins = { _, _ -> true },
                        onRecordResult = { _, _, _, _, _, _ -> },
                        onExitToHub = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.mainClock.advanceTimeBy(2_100)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sliding Puzzle 3×3 • Langkah: 0 • Waktu: 2s").assertIsDisplayed()

        // Background the screen -> flush recomposition -> timer must freeze at 2s
        composeRule.runOnUiThread {
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(3_500)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sliding Puzzle 3×3 • Langkah: 0 • Waktu: 2s").assertIsDisplayed()

        // Return to foreground -> flush recomposition -> timer resumes from 2s -> 3s
        composeRule.runOnUiThread {
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1_100)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sliding Puzzle 3×3 • Langkah: 0 • Waktu: 3s").assertIsDisplayed()
    }
}
