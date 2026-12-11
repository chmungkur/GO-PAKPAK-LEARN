package com.gopakpak.learn

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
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
class GplComposeAppUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderAppShell(uiState: GplUiState) {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                GplAppShell(
                    uiState = uiState,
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
    }

    @Test
    fun homeLearnNoVerificationBadgesAndRewardedAdUnlockDialogFlow() {
        val sampleState = GplUiState(
            profile = LearnerProfileEntity(
                displayName = "Sahabat Uji",
                xp = 240,
                coins = 150,
                streakDays = 4
            ),
            settings = UserSettingsEntity(darkMode = false, soundEnabled = true),
            learnedCount = 12
        )

        renderAppShell(sampleState)

        // Home screen displays greeting and bottom navigation
        composeRule.onNodeWithText("Njuah-njuah, Sahabat Uji!").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_learn").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_games").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_profile").assertIsDisplayed()

        // Navigate to Learn tab -> open Kosakata Dasar -> verify NO "Perlu Verifikasi" badge appears
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.onNodeWithTag("learn_topic_kosakata").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("learn_topic_kosakata").performClick()
        composeRule.onNodeWithText("Kosakata Dasar").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Perlu Verifikasi", substring = true)
                .fetchSemanticsNodes().size
        )
        composeRule.onNodeWithTag("lesson_mode_flashcard").performScrollTo().performClick()
        composeRule.onNodeWithTag("vocab_flashcard_card").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // Navigate to Game Hub -> verify 3 playable and 3 ad-locked bonus games
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_wordquest").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("game_play_cocokkan").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("game_play_susunkalimat").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(3)
        composeRule.onNodeWithTag("game_locked_tebakgambar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("game_locked_puzzlegambar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("game_locked_tekateki").performScrollTo().assertIsDisplayed()

        // Tap locked bonus game -> verify Rewarded Ad unlock prompt appears
        composeRule.onNodeWithTag("game_locked_tebakgambar").performClick()
        composeRule.onNodeWithTag("unlock_ad_button_tebak_gambar").assertIsDisplayed()
        composeRule.onNodeWithText("Tonton Iklan Reward").assertIsDisplayed()
        composeRule.onNodeWithText("Ketuk tombol", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Nanti Saja").performClick()

        // Navigate to Profile tab -> Settings -> verify all 6 game reset options exist
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.onNodeWithTag("profile_menu_settings").performScrollTo().performClick()
        composeRule.onNodeWithText("Reset Progres Tebak Gambar Budaya").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Reset Progres Puzzle Gambar Pakpak").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Reset Progres Teka-Teki Pakpak").performScrollTo().assertIsDisplayed()
    }
}
