package com.gopakpak.learn

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.components.GplRewardedCoinsButton
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.screens.QuizArenaScreen
import com.gopakpak.learn.ui.screens.ReadingWritingScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage4AuditAndPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun launchShell(
        darkTheme: Boolean = false,
        gameSummaries: Map<String, GameSummaryEntity> = emptyMap()
    ) {
        val state = GplUiState(
            profile = LearnerProfileEntity(
                displayName = "Pengguna Tahap 4",
                xp = 450,
                coins = 250,
                streakDays = 6
            ),
            settings = UserSettingsEntity(darkMode = darkTheme, soundEnabled = false),
            learnedCount = 24,
            unlockedBonusGames = setOf("tebak_gambar", "puzzle_gambar", "teka_teki"),
            gameSummaries = gameSummaries
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = darkTheme) {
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
    }

    @Test
    fun quizArenaShowsEducationalFeedbackBannerAndAdvancesOnNext() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                QuizArenaScreen(
                    mode = "kuis",
                    onPlaySfx = {},
                    onCompleteQuiz = { _, _, _, _ -> },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("Pertanyaan 1/10").assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("quiz_feedback_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quiz_next_btn").performScrollTo().performClick()
        composeRule.onNodeWithText("Pertanyaan 2/10").assertIsDisplayed()
    }

    @Test
    fun readingWritingSupportsHighlightedMultipleChoiceAndWordOrderFlowRow() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                ReadingWritingScreen(
                    mode = "membaca",
                    onPlaySfx = {},
                    onCompleteSession = { _, _, _, _ -> },
                    onBack = {}
                )
            }
        }

        // MultipleChoice highlights option, reveals feedback banner, and advances
        composeRule.onNodeWithTag("rw_mc_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("rw_feedback_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("rw_next_btn").performScrollTo().performClick()
        composeRule.onNodeWithText("Soal 2 / 8").assertIsDisplayed()

        // Switch to WordOrder ("menyusun") and verify chip selection counter + reset button
        composeRule.onNodeWithTag("rw_mode_menyusun").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rw_word_chip_0").performScrollTo().performClick()
        composeRule.onNodeWithText("1/", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Ulangi").performScrollTo().performClick()
        composeRule.onNodeWithText("0/", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun cocokkanKataShowsProgressSummaryAndCompletedLevelBadge() {
        launchShell(
            gameSummaries = mapOf(
                "cocokkan_kata" to GameSummaryEntity(
                    gameId = "cocokkan_kata",
                    unlockedLevel = 3,
                    bestScore = 820
                )
            )
        )

        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_cocokkan").performScrollTo().performClick()

        composeRule.onNodeWithText("Level Terbuka: 3/10 • Skor Terbaik: 820").assertIsDisplayed()
        composeRule.onNodeWithText("Level 1 • Selesai ✓").assertIsDisplayed()
        composeRule.onAllNodesWithText("Ulangi")[0].assertIsDisplayed()
    }

    @Test
    fun tebakGambarShowsProgressSummaryCompletedLevelAndCulturalNote() {
        launchShell(
            darkTheme = true,
            gameSummaries = mapOf(
                "tebak_gambar" to GameSummaryEntity(
                    gameId = "tebak_gambar",
                    unlockedLevel = 2,
                    bestScore = 410
                )
            )
        )

        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_tebakgambar").performScrollTo().performClick()

        composeRule.onNodeWithText("Level Terbuka: 2/3 • Skor Terbaik: 410").assertIsDisplayed()
        composeRule.onNodeWithText("Level 1 • Ikon Budaya Pakpak ✓").assertIsDisplayed()
        composeRule.onNodeWithText("Pelestarian Bahasa & Budaya Pakpak")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun starRatingAccessibilityAndRewardLimitManagerEnforceContract() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("gpl_reward_limits_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        assertTrue(GPLRewardLimitManager.canReceiveReward(context))
        assertTrue(GPLRewardLimitManager.recordSuccessfulReward(context))
        assertEquals(1, GPLRewardLimitManager.rewardCount(context))
        assertTrue(GPLRewardLimitManager.cooldownRemaining(context) > 0L)
        assertFalse(GPLRewardLimitManager.canReceiveReward(context))
        assertFalse(GPLRewardLimitManager.recordSuccessfulReward(context))

        composeRule.setContent {
            GplAppTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    GplStarRatingRow(stars = 2)
                    GplRewardedCoinsButton(
                        rewardSourceLabel = "Tes",
                        onCoinsEarned = { _, _ -> },
                        onStatusMessage = {}
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Perolehan 2 dari 3 bintang").assertIsDisplayed()
        composeRule.onNodeWithTag("rewarded_ad_coins_button").assertDoesNotExist()
    }

    @Test
    fun rewardedCoinsButtonAppearsWhenAdsOverrideEnabled() {
        GPLAdsManager.testAdsEnabledOverride = true
        try {
            composeRule.setContent {
                GplAppTheme(darkTheme = true) {
                    GplRewardedCoinsButton(
                        rewardSourceLabel = "Tes Aktif",
                        onCoinsEarned = { _, _ -> },
                        onStatusMessage = {}
                    )
                }
            }
            composeRule.onNodeWithTag("rewarded_ad_coins_button").assertIsDisplayed()
        } finally {
            GPLAdsManager.testAdsEnabledOverride = null
        }
    }
}
