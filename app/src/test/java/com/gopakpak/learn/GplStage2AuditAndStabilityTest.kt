package com.gopakpak.learn

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.screens.SusunKalimatScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage2AuditAndStabilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val bright = maxOf(l1, l2)
        val dark = minOf(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    @Test
    fun darkModeSemanticTokensMeetWcagContrastMinimums() {
        var darkGoldSoftRatio = 0.0
        var darkGoldSoftSecondaryRatio = 0.0
        var darkActionButtonRatio = 0.0
        var darkTileRatio = 0.0
        var darkSuccessButtonRatio = 0.0
        var darkToastRatio = 0.0
        var darkSurfaceTextRatio = 0.0

        composeRule.setContent {
            GplAppTheme(darkTheme = true) {
                val c = LocalGplColors.current
                darkGoldSoftRatio = contrastRatio(c.onGoldSoft, c.goldSoft)
                darkGoldSoftSecondaryRatio = contrastRatio(c.onGoldSoftSecondary, c.goldSoft)
                darkActionButtonRatio = contrastRatio(c.onActionContainer, c.actionContainer)
                darkTileRatio = contrastRatio(c.onTileContainer, c.tileContainer)
                darkSuccessButtonRatio = contrastRatio(c.onSuccess, c.success)
                darkToastRatio = contrastRatio(Color.White, c.toastContainer)
                darkSurfaceTextRatio = contrastRatio(c.textPrimary, c.surface)
            }
        }
        composeRule.waitForIdle()

        assertTrue("onGoldSoft on goldSoft contrast: $darkGoldSoftRatio", darkGoldSoftRatio >= 4.5)
        assertTrue("onGoldSoftSecondary on goldSoft contrast: $darkGoldSoftSecondaryRatio", darkGoldSoftSecondaryRatio >= 4.5)
        assertTrue("onActionContainer on actionContainer contrast: $darkActionButtonRatio", darkActionButtonRatio >= 4.5)
        assertTrue("onTileContainer on tileContainer contrast: $darkTileRatio", darkTileRatio >= 4.5)
        assertTrue("onSuccess on success contrast: $darkSuccessButtonRatio", darkSuccessButtonRatio >= 4.5)
        assertTrue("White on toastContainer contrast: $darkToastRatio", darkToastRatio >= 4.5)
        assertTrue("textPrimary on surface contrast: $darkSurfaceTextRatio", darkSurfaceTextRatio >= 4.5)
    }

    @Test
    fun darkModeShellRendersHomeAndGameHubCleanly() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Sahabat Gelap", xp = 500, coins = 90),
            settings = UserSettingsEntity(darkMode = true, soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = true) {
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
                    onSpendCoins = { _, _ -> true },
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
        composeRule.onNodeWithText("Njuah-njuah, Sahabat Gelap!").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_wordquest").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun susunKalimatPreservesLevelAndRoundIndexAcrossConfigurationRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Rotasi", coins = 100),
            settings = UserSettingsEntity()
        )
        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                SusunKalimatScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("sk_level_1").performClick()
        composeRule.onNodeWithText("Kalimat 1/5").assertIsDisplayed()
        composeRule.onNodeWithTag("sk_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("sk_next_button").performScrollTo().performClick()
        composeRule.onNodeWithText("Kalimat 2/5").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Susun Kalimat • Level 1").assertIsDisplayed()
        composeRule.onNodeWithText("Kalimat 2/5").assertIsDisplayed()
    }

    @Test
    fun puzzleGambarPreservesBoardMovesAndAsyncTilesAcrossConfigurationRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Puzzle", coins = 100),
            settings = UserSettingsEntity()
        )
        restorationTester.setContent {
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

        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.onNodeWithTag("pz_board").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        for (pos in 0..8) {
            composeRule.onNodeWithTag("pz_tile_$pos").performClick()
            val movedOnce = composeRule.onAllNodesWithText("Langkah: 1", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (movedOnce) break
        }
        composeRule.onNodeWithText("Langkah: 1", substring = true).performScrollTo().assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Puzzle 1: Sopo Mbelin").assertIsDisplayed()
        composeRule.onNodeWithText("Langkah: 1", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun bannerDestroyDetachesChildrenAndHidesContainerSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = FrameLayout(context).apply {
            visibility = View.VISIBLE
            addView(View(context))
        }
        assertEquals(1, container.childCount)

        GPLBannerAd.destroy(container)

        assertEquals(0, container.childCount)
        assertEquals(View.GONE, container.visibility)
    }
}
