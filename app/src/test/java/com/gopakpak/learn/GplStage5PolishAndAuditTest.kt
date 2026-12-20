package com.gopakpak.learn

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.CustomPuzzleSessionEntity
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.LegacyMigrationHelper
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.ui.screens.CocokkanKataScreen
import com.gopakpak.learn.ui.screens.GameHubScreen
import com.gopakpak.learn.ui.screens.SusunKalimatScreen
import com.gopakpak.learn.ui.screens.TebakGambarBudayaScreen
import com.gopakpak.learn.ui.screens.TekaTekiScreen
import com.gopakpak.learn.ui.screens.WordQuestScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class GplStage5PolishAndAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun baseState(coins: Int = 300): GplUiState = GplUiState(
        profile = LearnerProfileEntity(displayName = "Penguji Tahap 5", coins = coins),
        settings = UserSettingsEntity(darkMode = false, soundEnabled = false)
    )

    @Test
    fun gameHubDisplays7GamesCountIncludesCustomCompletionsAndAllUnlocked() {
        val openedGames = mutableListOf<String>()
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Penguji Hub", coins = 120),
            settings = UserSettingsEntity(soundEnabled = false),
            gameSummaries = mapOf(
                "cocokkan_kata" to GameSummaryEntity(
                    gameId = "cocokkan_kata",
                    unlockedLevel = 2,
                    bestScore = 340,
                    gamesPlayed = 3
                )
            ),
            customPuzzleSessions = listOf(
                CustomPuzzleSessionEntity(
                    sessionId = 1L,
                    photoId = "p1",
                    photoTitle = "Foto 1",
                    mode = "SLIDING",
                    cols = 3,
                    rows = 3,
                    status = "COMPLETED",
                    moves = 12,
                    elapsedSeconds = 20,
                    mistakes = 0
                ),
                CustomPuzzleSessionEntity(
                    sessionId = 2L,
                    photoId = "p1",
                    photoTitle = "Foto 1",
                    mode = "SLIDING",
                    cols = 3,
                    rows = 3,
                    status = "ABANDONED",
                    moves = 4,
                    elapsedSeconds = 5,
                    mistakes = 0
                )
            )
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                GameHubScreen(
                    uiState = state,
                    onOpenWordQuest = { openedGames += "wq" },
                    onOpenCocokkanKata = { openedGames += "ck" },
                    onOpenSusunKalimat = { openedGames += "sk" },
                    onOpenTebakGambar = { openedGames += "tg" },
                    onOpenPuzzleGambar = { openedGames += "pz" },
                    onOpenTekaTeki = { openedGames += "tt" },
                    onOpenCustomPhotoPuzzle = { openedGames += "custom" }
                )
            }
        }

        composeRule.onNodeWithText("🎮 Arena Edukasi Pakpak • 7 Game").assertIsDisplayed()
        composeRule.onNodeWithText("4").assertIsDisplayed() // 3 gamesPlayed + 1 COMPLETED custom puzzle

        composeRule.onNodeWithTag("game_hub_list")
            .performScrollToNode(SemanticsMatcher.expectValue(SemanticsProperties.Text, listOf("Permainan Tersedia (7)").map { androidx.compose.ui.text.AnnotatedString(it) }))
        composeRule.onNodeWithText("Permainan Tersedia (7)").assertIsDisplayed()

        val gameTags = listOf(
            "game_play_wordquest",
            "game_play_cocokkan",
            "game_play_susunkalimat",
            "game_play_tebakgambar",
            "game_play_puzzlegambar",
            "game_play_tekateki",
            "game_play_custompuzzle"
        )
        gameTags.forEach { tag ->
            composeRule.onNodeWithTag("game_hub_list").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed().assertIsEnabled().performClick()
        }
        assertEquals(listOf("wq", "ck", "sk", "tg", "pz", "tt", "custom"), openedGames)
    }

    @Test
    fun repositoryGatesAchievementsOnPassedRoundsAndWordQuestZeroStars() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        val db = GplDatabase.getInstance(context)
        repo.ensureInitialized()
        repo.clearLearningHistory()
        repo.resetGameProgress("wordquest")
        repo.resetGameProgress("cocokkan_kata")
        repo.resetGameProgress("susun_kalimat")
        db.achievementDao().upsertAll(LegacyMigrationHelper.defaultAchievementCatalog())

        // 0 stars MUST NOT mark Word Quest level passed even if passed=true is passed in
        repo.recordWordQuestResult(
            world = QuestWorld.INTRODUCTION,
            level = 1,
            stars = 0,
            score = 90,
            correctCount = 1,
            mistakes = 4,
            passed = true
        )
        val wqLv1 = repo.wordQuestLevelsFlow.first()["w1_l1"]
        assertFalse(wqLv1?.completed == true)
        assertFalse(PakpakWordQuestProgress.isLevelCompleted(context, QuestWorld.INTRODUCTION, 1))

        // 3 failed rounds in Cocokkan Kata & Susun Kalimat MUST NOT unlock achievements
        repeat(3) {
            repo.recordCocokkanKataResult(level = 1, score = 50, stars = 0, matchedPairs = 4, mistakes = 5, passed = false)
            repo.recordSusunKalimatResult(level = 1, score = 50, stars = 0, correctCount = 1, mistakes = 4, passed = false)
        }
        val afterFailures = repo.achievementsFlow.first().associateBy { it.id }
        assertFalse(afterFailures.getValue("matcher_pro").unlocked)
        assertEquals(0, afterFailures.getValue("matcher_pro").progress)
        assertFalse(afterFailures.getValue("sentence_builder").unlocked)
        assertEquals(0, afterFailures.getValue("sentence_builder").progress)

        // 3 passed rounds DO unlock matcher_pro and sentence_builder
        repeat(3) {
            repo.recordCocokkanKataResult(level = 1, score = 320, stars = 2, matchedPairs = 4, mistakes = 1, passed = true)
            repo.recordSusunKalimatResult(level = 1, score = 360, stars = 2, correctCount = 4, mistakes = 1, passed = true)
        }
        val afterPasses = repo.achievementsFlow.first().associateBy { it.id }
        assertTrue(afterPasses.getValue("matcher_pro").unlocked)
        assertEquals(3, afterPasses.getValue("matcher_pro").progress)
        assertTrue(afterPasses.getValue("sentence_builder").unlocked)
        assertEquals(3, afterPasses.getValue("sentence_builder").progress)
    }

    @Test
    fun customPuzzleCompletionUpdatesDailyStreakAndUnlocksFirstStepAchievement() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = GplRepository.getInstance(context)
        val db = GplDatabase.getInstance(context)
        repo.ensureInitialized()
        db.profileDao().upsertProfile(LearnerProfileEntity(streakDays = 0, totalSessions = 0, lastActiveEpochDay = 0L))
        db.achievementDao().upsertAll(LegacyMigrationHelper.defaultAchievementCatalog())

        repo.saveCustomPuzzlePhoto(
            CustomPuzzlePhotoEntity(
                photoId = "stage5_photo",
                title = "Foto Tahap 5",
                imagePath = "/tmp/fake_img.jpg",
                thumbPath = "/tmp/fake_thumb.jpg",
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 3,
                defaultRows = 3
            )
        )

        repo.recordCustomPuzzleSession(
            photoId = "stage5_photo",
            photoTitle = "Foto Tahap 5",
            mode = "SLIDING",
            cols = 3,
            rows = 3,
            status = "COMPLETED",
            moves = 14,
            elapsedSeconds = 18,
            mistakes = 0
        )

        val profile = repo.profileFlow.first()
        val achievements = repo.achievementsFlow.first().associateBy { it.id }
        assertTrue(profile.streakDays >= 1)
        assertTrue(profile.totalSessions >= 1)
        assertTrue(achievements.getValue("first_step").unlocked)
    }

    @Test
    fun wordQuestExitConfirmationProtectsMidRoundProgressAndAllowsZeroProgressExit() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                WordQuestScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        // Enter World 1 -> Level 1
        composeRule.onNodeWithTag("wq_world_1").performClick()
        composeRule.onNodeWithTag("wq_level_1").performClick()
        composeRule.onNodeWithText("Pengenalan Kata • Level 1").assertIsDisplayed()

        // 0 progress exits immediately
        composeRule.onNodeWithText("Daftar Level").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("wq_level_1").assertIsDisplayed()

        // Re-enter and activate free hint (progress > 0)
        composeRule.onNodeWithTag("wq_level_1").performClick()
        composeRule.onNodeWithTag("wq_hint_btn").performClick()
        composeRule.waitUntil(2_000) {
            composeRule.onAllNodesWithText("Petunjuk Aktif").fetchSemanticsNodes().isNotEmpty()
        }

        // Tapping Daftar Level shows dialog -> Lanjutkan keeps progress
        composeRule.onNodeWithText("Daftar Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gpl_exit_confirm_stay").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Petunjuk Aktif").assertIsDisplayed()

        // Tapping Daftar Level -> Keluar returns to level list
        composeRule.onNodeWithText("Daftar Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_leave").performClick()
        composeRule.onNodeWithTag("wq_level_1").assertIsDisplayed()
    }

    @Test
    fun cocokkanKataExitConfirmationProtectsMidRoundProgressAndAllowsZeroProgressExit() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.onNodeWithText("Cocokkan Kata • Level 1").assertIsDisplayed()

        // 0 progress exits immediately
        composeRule.onNodeWithText("Level").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("ck_level_1").assertIsDisplayed()

        // Re-enter, wait past 3s preview countdown, and tap a left tile to start progress
        composeRule.onNodeWithTag("ck_level_1").performClick()
        repeat(4) {
            composeRule.mainClock.advanceTimeBy(1_100L)
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("ck_left_0").performClick()

        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gpl_exit_confirm_stay").performClick()
        composeRule.onNodeWithText("Cocokkan Kata • Level 1").assertIsDisplayed()

        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_leave").performClick()
        composeRule.onNodeWithTag("ck_level_1").assertIsDisplayed()
    }

    @Test
    fun susunKalimatExitConfirmationProtectsMidRoundProgressAndAllowsZeroProgressExit() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                SusunKalimatScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.waitUntil(4_000) {
            composeRule.onAllNodesWithTag("sk_level_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sk_level_1").performClick()
        composeRule.onNodeWithText("Susun Kalimat • Level 1").assertIsDisplayed()

        // 0 progress exits immediately
        composeRule.onNodeWithText("Level").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("sk_level_1").assertIsDisplayed()

        // Re-enter and answer first sentence
        composeRule.onNodeWithTag("sk_level_1").performClick()
        composeRule.onNodeWithTag("sk_option_0").performClick()
        composeRule.onNodeWithTag("sk_feedback_banner").assertIsDisplayed()

        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gpl_exit_confirm_stay").performClick()
        composeRule.onNodeWithTag("sk_feedback_banner").assertIsDisplayed()

        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_leave").performClick()
        composeRule.onNodeWithTag("sk_level_1").assertIsDisplayed()
    }

    @Test
    fun tebakGambarExitConfirmationProtectsMidRoundProgressAndAllowsZeroProgressExit() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TebakGambarBudayaScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("tg_level_1").performClick()
        composeRule.onNodeWithText("Tebak Gambar • Level 1").assertIsDisplayed()

        // 0 progress exits immediately
        composeRule.onNodeWithText("Level").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tg_level_1").assertIsDisplayed()

        // Re-enter and select an answer
        composeRule.onNodeWithTag("tg_level_1").performClick()
        composeRule.onNodeWithTag("tg_option_0").performClick()
        composeRule.onNodeWithTag("tg_next_button").assertIsDisplayed()

        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gpl_exit_confirm_stay").performClick()
        composeRule.onNodeWithTag("tg_next_button").assertIsDisplayed()

        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_leave").performClick()
        composeRule.onNodeWithTag("tg_level_1").assertIsDisplayed()
    }

    @Test
    fun tekaTekiExitConfirmationProtectsMidRoundProgressAndFinishedStateExitsDirectly() {
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TekaTekiScreen(
                    uiState = baseState(),
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("tt_level_1").performClick()
        composeRule.onNodeWithText("Teka-Teki • Level 1").assertIsDisplayed()

        // 0 progress exits immediately
        composeRule.onNodeWithText("Level").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tt_level_1").assertIsDisplayed()

        // Re-enter and open free clue 2
        composeRule.onNodeWithTag("tt_level_1").performClick()
        composeRule.onNodeWithTag("tt_clue2_btn").performClick()
        composeRule.onNodeWithText("Petunjuk 2").assertIsDisplayed()

        // Exit confirmation -> Lanjutkan preserves Clue 2
        composeRule.onNodeWithText("Level").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gpl_exit_confirm_stay").performClick()
        composeRule.onNodeWithText("Petunjuk 2").assertIsDisplayed()

        // Finish the level cleanly by answering all rounds -> finished == true
        var safety = 0
        while (composeRule.onAllNodesWithTag("tt_result_card").fetchSemanticsNodes().isEmpty() && safety < 6) {
            composeRule.onNodeWithTag("tt_option_0").performClick()
            composeRule.onNodeWithTag("tt_next_button").performClick()
            safety++
        }
        composeRule.onNodeWithTag("tt_result_card").assertIsDisplayed()

        // Top Level button exits immediately when finished == true without dialog
        composeRule.onNodeWithText("Level").performClick()
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tt_level_1").assertIsDisplayed()
    }
}
