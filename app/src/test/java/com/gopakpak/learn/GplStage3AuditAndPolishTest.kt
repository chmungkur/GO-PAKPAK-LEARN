package com.gopakpak.learn

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.audio.GPLAudioManager
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.LessonProgressEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.notifications.StudyReminderBootReceiver
import com.gopakpak.learn.notifications.StudyReminderScheduler
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.screens.LessonDetailScreen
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
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage3AuditAndPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun localEpochDayAndStreakRespectIndonesianTimezoneMorningAndNight() {
        val wib = TimeZone.getTimeZone("Asia/Jakarta")
        val day1Morning = Calendar.getInstance(wib).apply {
            set(2026, Calendar.MARCH, 10, 5, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val day1Night = Calendar.getInstance(wib).apply {
            set(2026, Calendar.MARCH, 10, 23, 45, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val day2EarlyMorning = Calendar.getInstance(wib).apply {
            set(2026, Calendar.MARCH, 11, 6, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val d1m = GplRepository.localEpochDay(day1Morning, wib)
        val d1n = GplRepository.localEpochDay(day1Night, wib)
        val d2m = GplRepository.localEpochDay(day2EarlyMorning, wib)

        // Same local WIB calendar day despite crossing UTC midnight at 07:00 WIB
        assertEquals(d1m, d1n)
        // Next local WIB calendar day advances by exactly 1
        assertEquals(d1m + 1L, d2m)

        assertEquals(1, GplRepository.calculateNextStreak(0L, d1m, 1))
        assertEquals(4, GplRepository.calculateNextStreak(d1m, d1n, 4))
        assertEquals(5, GplRepository.calculateNextStreak(d1n, d2m, 4))
        assertEquals(1, GplRepository.calculateNextStreak(d1m, d2m + 2L, 9))
    }

    @Test
    fun reminderSchedulerCalculates1900LocalAndBootReceiverIgnoresUnrelatedActions() {
        val wib = TimeZone.getTimeZone("Asia/Jakarta")
        val before19 = Calendar.getInstance(wib).apply {
            set(2026, Calendar.APRIL, 5, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val after19 = Calendar.getInstance(wib).apply {
            set(2026, Calendar.APRIL, 5, 21, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val calBefore = Calendar.getInstance(wib).apply {
            timeInMillis = StudyReminderScheduler.nextTriggerTimeMillis(before19, wib)
        }
        assertEquals(5, calBefore.get(Calendar.DAY_OF_MONTH))
        assertEquals(19, calBefore.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, calBefore.get(Calendar.MINUTE))

        val calAfter = Calendar.getInstance(wib).apply {
            timeInMillis = StudyReminderScheduler.nextTriggerTimeMillis(after19, wib)
        }
        assertEquals(6, calAfter.get(Calendar.DAY_OF_MONTH))
        assertEquals(19, calAfter.get(Calendar.HOUR_OF_DAY))

        // Should safely no-op for unknown actions
        val context = ApplicationProvider.getApplicationContext<Context>()
        StudyReminderBootReceiver().onReceive(context, Intent("com.example.UNRELATED"))
    }

    @Test
    fun audioManagerHandlesBgmToggleAndReleaseSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audio = GPLAudioManager.getInstance(context)
        audio.onForegroundChanged(true)
        audio.applySettings(soundEnabled = true, bgmEnabled = true, sfxVolume = 0.8f, bgmVolume = 0.4f)
        audio.applySettings(soundEnabled = true, bgmEnabled = false, sfxVolume = 0.8f, bgmVolume = 0.4f)
        assertFalse(audio.bgmEnabled)
        audio.release()
    }

    @Test
    fun homeOnboardingGuideNavigatesToFirstLessonAndCanBeDismissed() {
        var dismissedCount = 0
        val initialState = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pemula", totalSessions = 0),
            settings = UserSettingsEntity(soundEnabled = false),
            onboardingDismissed = false
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                GplAppShell(
                    uiState = initialState,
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
                    onResetGameProgress = {},
                    onDismissOnboarding = { dismissedCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("home_onboarding_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_onboarding_start").performClick()
        composeRule.waitForIdle()

        assertEquals(1, dismissedCount)
        composeRule.onNodeWithTag("lesson_complete_button").assertIsDisplayed()
    }

    @Test
    fun lessonDetailKalimatShowsEmptyStateAndFlashcardFlipSurvivesRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val topicState = androidx.compose.runtime.mutableStateOf("kosakata")
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "kosakata", coins = 100),
            lessonProgress = mapOf("kosakata" to LessonProgressEntity("kosakata", completed = false))
        )

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                LessonDetailScreen(
                    topicId = topicState.value,
                    uiState = state,
                    onToggleCompleted = { _, _ -> },
                    onMarkWordLearned = { _, _ -> },
                    onToggleFavorite = { _, _, _, _ -> }
                )
            }
        }

        // Flip flashcard and verify flip survives restoration
        composeRule.onNodeWithTag("lesson_mode_flashcard").performClick()
        composeRule.onNodeWithTag("vocab_flashcard_card").performClick()
        composeRule.onNodeWithText("ARTI BAHASA INDONESIA").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ARTI BAHASA INDONESIA").assertIsDisplayed()

        // Switch to kalimat and verify empty state appears for unmatched query
        composeRule.runOnUiThread { topicState.value = "kalimat" }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_input").performTextInput("zzzz_tidak_ada_123")
        composeRule.onNodeWithText("Kalimat tidak ditemukan").assertIsDisplayed()
    }
}
