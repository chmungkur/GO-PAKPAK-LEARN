package com.gopakpak.learn

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.data.local.FavoriteEntity
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.screens.ConversationDetailScreen
import com.gopakpak.learn.ui.screens.FavoritesScreen
import com.gopakpak.learn.ui.screens.GameHubScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage5AuditAndPolishTest {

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
    fun brandAccentMeetsWcagContrastOnSurfaceInBothLightAndDarkModes() {
        var lightRatio = 0.0
        var darkRatio = 0.0

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                val c = LocalGplColors.current
                lightRatio = contrastRatio(c.brandAccent, c.surface)
            }
            GplAppTheme(darkTheme = true) {
                val c = LocalGplColors.current
                darkRatio = contrastRatio(c.brandAccent, c.surface)
            }
        }
        composeRule.waitForIdle()

        assertTrue("Light brandAccent on surface contrast: $lightRatio", lightRatio >= 4.5)
        assertTrue("Dark brandAccent on surface contrast: $darkRatio", darkRatio >= 4.5)
    }

    @Test
    fun gameHubAllowsDirectPlayForAllSixGamesEvenWithLowCoinsAndEmptyUnlockSet() {
        val lowCoinState = GplUiState(
            profile = LearnerProfileEntity(displayName = "Baru", coins = 25),
            unlockedBonusGames = emptySet()
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                GplAppShell(
                    uiState = lowCoinState,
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
                    onSpendCoins = { _, _ -> false },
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

        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_hub_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("game_play_tebakgambar").performScrollTo().assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("game_play_puzzlegambar").performScrollTo().assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("game_play_tekateki").performScrollTo().assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("game_locked_tebakgambar").assertDoesNotExist()
        composeRule.onNodeWithTag("game_locked_puzzlegambar").assertDoesNotExist()
        composeRule.onNodeWithTag("game_locked_tekateki").assertDoesNotExist()

        composeRule.onNodeWithTag("game_play_tebakgambar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Level 1 • Ikon Budaya Pakpak").assertIsDisplayed()
    }

    @Test
    fun learnScreenDisplaysProgressAcrossConversationReadWriteAndQuizTabs() {
        val (firstCategory, firstDialogs) = PakpakContentRepository.conversationsByCategory.first()
        val doneKeys = firstDialogs.take(2).map { "chat:$firstCategory:${it.title}" }.toSet()

        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pembelajar", xp = 300, coins = 120),
            settings = UserSettingsEntity(soundEnabled = false),
            completedContentKeys = doneKeys,
            gameSummaries = mapOf(
                "quiz" to GameSummaryEntity(gameId = "quiz", gamesPlayed = 4, bestScore = 90)
            )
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

        composeRule.onNodeWithTag("nav_tab_learn").performClick()

        // Tab 1: Percakapan progress
        composeRule.onNodeWithTag("learn_tab_1").performClick()
        composeRule.onNodeWithText("Progres Percakapan Sehari-hari").assertIsDisplayed()
        composeRule.onNodeWithText("2 dari 25 dialog selesai dipelajari").assertIsDisplayed()
        composeRule.onNodeWithText("2/${firstDialogs.size} Dialog").assertIsDisplayed()

        // Tab 2: Baca & Tulis header
        composeRule.onNodeWithTag("learn_tab_2").performClick()
        composeRule.onNodeWithText("Latihan Membaca & Menulis").assertIsDisplayed()

        // Tab 3: Evaluasi progress
        composeRule.onNodeWithTag("learn_tab_3").performClick()
        composeRule.onNodeWithText("Evaluasi & Kuis Pemahaman").assertIsDisplayed()
        composeRule.onNodeWithText("Sesi Selesai: 4 • Nilai Terbaik: 90%").assertIsDisplayed()
    }

    @Test
    fun conversationDetailShowsCompletedCheckmarkAndStepsBetweenDialogs() {
        val (category, dialogs) = PakpakContentRepository.conversationsByCategory.first()
        val firstDialog = dialogs[0]
        val secondDialog = dialogs[1]

        val state = GplUiState(
            completedContentKeys = setOf("chat:$category:${firstDialog.title}")
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                ConversationDetailScreen(
                    category = category,
                    uiState = state,
                    onToggleFavorite = { _, _, _, _ -> },
                    onFinishDialogue = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("1. ${firstDialog.title} ✓").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_detail_list").performScrollToNode(hasTestTag("chat_finish_button"))
        composeRule.onNodeWithTag("chat_finish_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("chat_detail_list").performScrollToNode(hasTestTag("chat_next_btn"))
        composeRule.onNodeWithTag("chat_next_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(secondDialog.title).assertIsDisplayed()
        composeRule.onNodeWithTag("chat_detail_list").performScrollToNode(hasTestTag("chat_finish_button"))
        composeRule.onNodeWithTag("chat_finish_button").assertIsEnabled()
    }

    @Test
    fun favoritesScreenScrollsAllTypeChipsWithoutClipping() {
        val sampleFavorites = listOf("Kosakata", "Kalimat", "Percakapan", "Umpama", "Materi").mapIndexed { i, type ->
            FavoriteEntity(key = "k$i", type = type, title = "Item $type", subtitle = "Arti $type")
        }
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                FavoritesScreen(
                    uiState = GplUiState(favorites = sampleFavorites),
                    onRemoveFavorite = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("favorites_filter_Materi").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Item Materi").assertIsDisplayed()
    }
}
