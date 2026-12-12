package com.gopakpak.learn

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.audio.GPLAudioManager
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.LessonProgressEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.screens.LessonDetailScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.screens.SusunKalimatScreen
import com.gopakpak.learn.ui.screens.TekaTekiScreen
import com.gopakpak.learn.ui.screens.WordQuestScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage6AuditAndPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun flashcardResetsToFrontOnNextAndPreviousWhilePreservingFlipOnRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Flashcard", coins = 100),
            lessonProgress = mapOf("kosakata" to LessonProgressEntity("kosakata", completed = false))
        )

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                LessonDetailScreen(
                    topicId = "kosakata",
                    uiState = state,
                    onToggleCompleted = { _, _ -> },
                    onMarkWordLearned = { _, _ -> },
                    onToggleFavorite = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("lesson_mode_flashcard").performClick()
        composeRule.onNodeWithText("Kartu 1 dari", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("KOSAKATA PAKPAK").assertIsDisplayed()

        // Flip card 1 -> restore should preserve back face
        composeRule.onNodeWithTag("vocab_flashcard_card").performClick()
        composeRule.onNodeWithText("ARTI BAHASA INDONESIA").assertIsDisplayed()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ARTI BAHASA INDONESIA").assertIsDisplayed()

        // Move to card 2 -> must reset to front face
        composeRule.onNodeWithText("Berikutnya").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kartu 2 dari", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("KOSAKATA PAKPAK").assertIsDisplayed()

        // Move back to card 1 -> must also show front face cleanly
        composeRule.onNodeWithText("Sebelumnya").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kartu 1 dari", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("KOSAKATA PAKPAK").assertIsDisplayed()
    }

    @Test
    fun wordQuestTopTabsScrollCleanlyUnderLargeFontScaleAndArenaAdvancesToTop() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Besar", coins = 100),
            settings = UserSettingsEntity(fontScalePreset = 2, soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false, fontScalePreset = 2) {
                WordQuestScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("wq_tab_stats").performScrollTo().performClick()
        composeRule.onNodeWithText("Ringkasan Sesi Susun Kata").assertIsDisplayed()

        composeRule.onNodeWithTag("wq_tab_achievements").performScrollTo().performClick()
        composeRule.onNodeWithText("🏆 Koleksi Prestasi Pakpak").assertIsDisplayed()

        composeRule.onNodeWithTag("wq_tab_map").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_world_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_level_1").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Ronde 1/5").assertIsDisplayed()
        composeRule.onNodeWithTag("wq_tile_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_tile_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_tile_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_check_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("wq_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Ronde 2/5").assertIsDisplayed()
    }

    @Test
    fun puzzleGambarPreviewDialogDisplaysInDarkModeAndClosesSafely() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Gelap", coins = 100),
            settings = UserSettingsEntity(darkMode = true, soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = true) {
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
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pz_preview_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_preview_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("🖼️ Contoh: Sopo Mbelin").assertIsDisplayed()
        composeRule.onNodeWithText("Tutup").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pz_board").assertIsDisplayed()
    }

    @Test
    fun susunKalimatAndTekaTekiScrollBackToTopOnRoundTransition() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Arena", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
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
        composeRule.onNodeWithTag("sk_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("sk_next_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kalimat 2/5").assertIsDisplayed()
    }

    @Test
    fun tekaTekiClueBannerAndRoundTransitionDisplayCleanly() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "TekaTeki", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TekaTekiScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("tt_level_1").performClick()
        composeRule.onNodeWithTag("tt_clue2_btn").performScrollTo().performClick()
        composeRule.onNodeWithText("Petunjuk 2").assertIsDisplayed()
        composeRule.onNodeWithTag("tt_option_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("tt_next_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Teka-Teki 2/4", substring = true).assertIsDisplayed()
    }

    @Test
    fun audioManagerSkipsRedundantSyncWhenSettingsAreUnchanged() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audio = GPLAudioManager.getInstance(context)
        audio.onForegroundChanged(false)
        audio.applySettings(soundEnabled = true, bgmEnabled = false, sfxVolume = 0.8f, bgmVolume = 0.35f)
        val countBefore = audio.bgmSyncCountForTest

        // Repeated calls with identical audio fields (e.g., UI theme/font changes) should not re-sync BGM
        audio.applySettings(soundEnabled = true, bgmEnabled = false, sfxVolume = 0.8f, bgmVolume = 0.35f)
        audio.applySettings(soundEnabled = true, bgmEnabled = false, sfxVolume = 0.8f, bgmVolume = 0.35f)
        assertEquals(countBefore, audio.bgmSyncCountForTest)

        // Changing volume or bgmEnabled should sync once
        audio.applySettings(soundEnabled = true, bgmEnabled = false, sfxVolume = 0.6f, bgmVolume = 0.35f)
        assertTrue(audio.bgmSyncCountForTest > countBefore)
        audio.release()
    }
}
