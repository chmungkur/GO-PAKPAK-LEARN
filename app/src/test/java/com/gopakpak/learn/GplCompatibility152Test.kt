package com.gopakpak.learn

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.FrameLayout
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.audio.GPLAudioManager
import com.gopakpak.learn.data.local.HistoryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.notifications.StudyReminderScheduler
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.screens.HistoryScreen
import com.gopakpak.learn.ui.screens.SettingsScreen
import com.gopakpak.learn.ui.screens.UmpamaScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplCompatibility152Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun versionAndAppIdentityMatchTargetRelease152() {
        assertEquals(6, BuildConfig.VERSION_CODE)
        assertEquals("1.5.2", BuildConfig.VERSION_NAME)
        assertEquals("com.gopakpak.learn.debug", BuildConfig.APPLICATION_ID)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.applicationInfo
        assertTrue((appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0)
    }

    @Test
    fun aboutScreenDisplaysDynamicVersion152InTopBarAndBody() {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pelajar 152", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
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

        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.onNodeWithTag("profile_menu_about").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("GO PAKPAK LEARN 1.5.2").assertIsDisplayed()
        composeRule.onNodeWithText("Versi 1.5.2 • Bahasa & Budaya Pakpak").assertIsDisplayed()
    }

    @Test
    fun gameRootYieldsToNavHostBackWhileNestedLevelPopsInsideGame() {
        var dispatcher: androidx.activity.OnBackPressedDispatcher? = null
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "BackTest", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )

        composeRule.setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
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

        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.onNodeWithTag("game_play_cocokkan").performScrollTo().performClick()
        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.onNodeWithText("Cocokkan Kata • Level 1").assertIsDisplayed()

        // First back exits active level back to level selector
        composeRule.runOnUiThread { dispatcher?.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ck_level_1").assertIsDisplayed()

        // Second back at game root yields cleanly to NavHost back stack -> returns to GameHub
        composeRule.runOnUiThread { dispatcher?.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pusat Permainan").assertIsDisplayed()
    }

    @Test
    fun settingsResetDialogSurvivesConfigurationRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pengaturan", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                SettingsScreen(
                    uiState = state,
                    onSetDarkMode = {},
                    onSetSoundEnabled = {},
                    onSetBgmEnabled = {},
                    onSetSfxVolume = {},
                    onSetBgmVolume = {},
                    onSetFontScalePreset = {},
                    onSetRemindersEnabled = {},
                    onResetGameProgress = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_reset_wordquest").performScrollTo().performClick()
        composeRule.onNodeWithText("Reset Progres Susun Kata (Word Quest)?").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reset Progres Susun Kata (Word Quest)?").assertIsDisplayed()
    }

    @Test
    fun historyClearDialogSurvivesConfigurationRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Riwayat", coins = 100),
            settings = UserSettingsEntity(soundEnabled = false),
            history = listOf(
                HistoryEntity(
                    id = 1L,
                    type = "Materi",
                    title = "Kosakata Dasar",
                    detail = "Selesai",
                    xpEarned = 20,
                    coinsEarned = 5,
                    timestamp = 1_700_000_000_000L
                )
            )
        )

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                HistoryScreen(
                    uiState = state,
                    onClearHistory = {}
                )
            }
        }

        composeRule.onNodeWithText("Bersihkan Riwayat Belajar").performClick()
        composeRule.onNodeWithText("Hapus Riwayat Belajar?").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hapus Riwayat Belajar?").assertIsDisplayed()
    }

    @Test
    fun umpamaDialogSurvivesConfigurationRestore() {
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Umpama", coins = 100)
        )
        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                UmpamaScreen(
                    dailyOnlyInitial = true,
                    uiState = state,
                    onToggleFavorite = { _, _, _, _ -> },
                    onLogUmpamaRead = {}
                )
            }
        }

        composeRule.onNodeWithText("✨ Umpama Hari Ini").performClick()
        composeRule.onNodeWithText("Makna Umpama").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Makna Umpama").assertIsDisplayed()
    }

    @Test
    fun bannerDestroyAndAudioForegroundLifecycleRunSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = FrameLayout(context)
        val owner = object : LifecycleOwner {
            private val reg = LifecycleRegistry(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val lifecycle: Lifecycle get() = reg
        }
        assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
        GPLBannerAd.destroy(container)

        val audio = GPLAudioManager.getInstance(context)
        audio.onForegroundChanged(true)
        audio.applySettings(soundEnabled = true, bgmEnabled = true, sfxVolume = 0.7f, bgmVolume = 0.3f)
        audio.onForegroundChanged(false)
        audio.release()

        val next = StudyReminderScheduler.nextTriggerTimeMillis(
            nowMillis = 1_700_000_000_000L,
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        )
        assertTrue(next > 1_700_000_000_000L)
        assertEquals(Intent.ACTION_BOOT_COMPLETED, "android.intent.action.BOOT_COMPLETED")
    }
}
