package com.gopakpak.learn

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.CustomPuzzleRecordEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.puzzle.PuzzleShareHelper
import com.gopakpak.learn.puzzle.PuzzleShareSummary
import com.gopakpak.learn.ui.screens.PuzzleGambarSendiriScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w320dp-h640dp")
class CustomPuzzleUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyStateAndLargeFontCompactLayoutRenderCleanlyWithEntryFromPuzzlePakpak() {
        var openedCustom = false
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pakpak", coins = 90),
            settings = UserSettingsEntity(fontScalePreset = 2, soundEnabled = false)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false, fontScalePreset = 2) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> false },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {},
                    onOpenCustomPhotoPuzzle = { openedCustom = true }
                )
            }
        }

        composeRule.onNodeWithTag("pz_open_custom_btn").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(openedCustom)
    }

    @Test
    fun customPhotoEmptyHubShowsGalleryAndCameraActionsAndDeleteConfirmIsIsolated() {
        val context = composeRule.activity
        val bmpA = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
        val savedA = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmpA, 1f, 0f, 0f)!! }
        bmpA.recycle()

        val photoA = CustomPuzzlePhotoEntity(
            photoId = savedA.photoId,
            title = "Danau Sicike-cike",
            imagePath = savedA.imagePath,
            thumbPath = savedA.thumbPath,
            sourceType = "GALLERY",
            defaultMode = "SLIDING",
            defaultCols = 3,
            defaultRows = 3
        )
        val recordA = CustomPuzzleRecordEntity(
            recordKey = "${photoA.photoId}_SLIDING_3x3",
            photoId = photoA.photoId,
            mode = "SLIDING",
            cols = 3,
            rows = 3,
            bestTimeSeconds = 32,
            bestMoves = 18,
            attempts = 2,
            completions = 2
        )

        var deletedId: String? = null
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 100),
            settings = UserSettingsEntity(fontScalePreset = 2, soundEnabled = false),
            customPuzzlePhotos = listOf(photoA),
            customPuzzleRecords = listOf(recordA)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false, fontScalePreset = 2) {
                PuzzleGambarSendiriScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onDeletePhoto = { deletedId = it }
                )
            }
        }

        composeRule.onNodeWithTag("cp_pick_gallery_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("cp_take_camera_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("cp_photo_card_${photoA.photoId}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("⏱️ 32d").assertIsDisplayed()
        composeRule.onNodeWithText("👣 18 langkah").assertIsDisplayed()

        // Cancel delete first -> should NOT delete
        composeRule.onNodeWithTag("cp_delete_${photoA.photoId}").performClick()
        composeRule.onNodeWithText("Hapus Foto Ini?").assertIsDisplayed()
        composeRule.onNodeWithTag("cp_cancel_delete_btn").performClick()
        assertNull(deletedId)

        // Confirm delete -> deletes only photoA
        composeRule.onNodeWithTag("cp_delete_${photoA.photoId}").performClick()
        composeRule.onNodeWithTag("cp_confirm_delete_btn").performClick()
        assertEquals(photoA.photoId, deletedId)

        CustomPuzzleStorage.deletePhotoFiles(savedA.imagePath, savedA.thumbPath)
    }

    @Test
    fun customPhotoPlaysSlidingModeAndGrantsBestHintOnce() {
        val context = composeRule.activity
        val bmp = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.CYAN) }
        val saved = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmp, 1f, 0f, 0f)!! }
        bmp.recycle()

        val photo = CustomPuzzlePhotoEntity(
            photoId = saved.photoId,
            title = "Foto Keluarga",
            imagePath = saved.imagePath,
            thumbPath = saved.thumbPath,
            sourceType = "CAMERA",
            defaultMode = "SLIDING",
            defaultCols = 3,
            defaultRows = 3
        )
        var spendCount = 0

        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 100),
            settings = UserSettingsEntity(soundEnabled = false),
            customPuzzlePhotos = listOf(photo)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarSendiriScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ ->
                        spendCount++
                        true
                    }
                )
            }
        }

        composeRule.onNodeWithTag("cp_play_${photo.photoId}").performScrollTo().performClick()
        composeRule.onNodeWithTag("cp_launch_start_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_tile_8").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_board").assertIsDisplayed()

        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            spendCount == 1 && composeRule.onAllNodesWithTag("pz_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, spendCount)
        composeRule.onNodeWithTag("pz_board").performScrollTo()
        composeRule.onNodeWithTag("pz_hint_arrow", useUnmergedTree = true).assertIsDisplayed()

        CustomPuzzleStorage.deletePhotoFiles(saved.imagePath, saved.thumbPath)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w840dp-h900dp")
    fun customPhotoJigsawCompletionShowsNewBestBadgesAndTriggersSharesheetOnlyOnTap() {
        val context = composeRule.activity
        val bmp = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.MAGENTA) }
        val saved = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmp, 1f, 0f, 0f)!! }
        bmp.recycle()

        val photo = CustomPuzzlePhotoEntity(
            photoId = saved.photoId,
            title = "Air Terjun Lae Mbilulu",
            imagePath = saved.imagePath,
            thumbPath = saved.thumbPath,
            sourceType = "GALLERY",
            defaultMode = "JIGSAW",
            defaultCols = 2,
            defaultRows = 2
        )

        var recordedStatus: String? = null
        var recordedMoves = 0
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 100),
            settings = UserSettingsEntity(soundEnabled = false),
            customPuzzlePhotos = listOf(photo)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarSendiriScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordSession = { _, _, _, _, _, status, moves, _, _ ->
                        recordedStatus = status
                        recordedMoves = moves
                        true to true
                    }
                )
            }
        }

        composeRule.onNodeWithTag("cp_play_${photo.photoId}").performClick()
        composeRule.onNodeWithTag("cp_launch_mode_JIGSAW").performClick()
        composeRule.onNodeWithTag("cp_launch_start_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty()
        }

        // Solve 2x2 Jigsaw by placing pieces 0, 1, 2, 3 into slots 0, 1, 2, 3
        for (pieceId in 0..3) {
            composeRule.onNodeWithTag("jg_tray").performScrollTo().performScrollToNode(hasTestTag("jg_tray_piece_$pieceId"))
            composeRule.onNodeWithTag("jg_tray_piece_$pieceId").performClick()
            composeRule.onNodeWithTag("jg_board").performScrollTo()
            composeRule.onNodeWithTag("jg_slot_$pieceId").performClick()
            composeRule.waitForIdle()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("cp_result_card").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("COMPLETED", recordedStatus)
        assertEquals(4, recordedMoves)

        composeRule.onNodeWithText("🏆 Rekor Waktu Terbaik Baru!").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("🏆 Rekor Langkah Terdikit Baru!").performScrollTo().assertIsDisplayed()

        // Ensure NO automatic share intent was launched before tapping Share
        val shadowAct = shadowOf(composeRule.activity)
        assertNull(shadowAct.nextStartedActivity)

        // Tap Share button -> launches Intent.ACTION_CHOOSER wrapping ACTION_SEND
        composeRule.onNodeWithTag("cp_share_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            shadowAct.peekNextStartedActivity() != null
        }

        val launchedIntent = shadowAct.nextStartedActivity
        assertNotNull(launchedIntent)
        assertEquals(Intent.ACTION_CHOOSER, launchedIntent.action)
        @Suppress("DEPRECATION")
        val innerIntent = launchedIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(innerIntent)
        assertEquals(Intent.ACTION_SEND, innerIntent?.action)
        assertEquals("image/png", innerIntent?.type)
        @Suppress("DEPRECATION")
        val extraStream = innerIntent?.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
        assertNotNull(extraStream)

        val extraText = innerIntent?.getStringExtra(Intent.EXTRA_TEXT)
        assertNotNull(extraText)
        assertTrue(extraText!!.contains("Saya baru menyelesaikan Puzzle \"Air Terjun Lae Mbilulu\""))
        assertTrue(extraText.contains("(Jigsaw Klasik 2×2)"))
        assertTrue(extraText.contains("dengan 4 langkah di GO PAKPAK LEARN!"))
        assertTrue(
            extraText.contains(
                "Mainkan sendiri dan rasakan sensasinya! Download sekarang di Play Store:\n" +
                    "https://play.google.com/store/apps/details?id=com.gopakpak.learn"
            )
        )

        CustomPuzzleStorage.deletePhotoFiles(saved.imagePath, saved.thumbPath)
    }

    @Test
    fun shareCaptionMatchesRequiredFormatAndDynamicValuesForBothModes() {
        val slidingSummary = PuzzleShareSummary(
            photoTitle = "Sopo Mbelin Keluarga",
            imagePath = "/tmp/unused.jpg",
            modeLabel = "Sliding Puzzle",
            gridLabel = "4×4",
            elapsedSeconds = 125,
            moves = 42,
            stars = 3,
            isNewBestTime = true,
            isNewBestMoves = false
        )
        val expectedSliding =
            "Saya baru menyelesaikan Puzzle \"Sopo Mbelin Keluarga\" (Sliding Puzzle 4×4) " +
                "dalam 2m 05d dengan 42 langkah di GO PAKPAK LEARN!\n\n" +
                "Mainkan sendiri dan rasakan sensasinya! Download sekarang di Play Store:\n" +
                "https://play.google.com/store/apps/details?id=com.gopakpak.learn"
        assertEquals(expectedSliding, PuzzleShareHelper.buildShareCaption(slidingSummary))

        val jigsawSummary = PuzzleShareSummary(
            photoTitle = "Danau Sicike-cike",
            imagePath = "/tmp/unused2.jpg",
            modeLabel = "Jigsaw Klasik",
            gridLabel = "3×5",
            elapsedSeconds = 48,
            moves = 15,
            stars = 3,
            isNewBestTime = false,
            isNewBestMoves = true
        )
        val expectedJigsaw =
            "Saya baru menyelesaikan Puzzle \"Danau Sicike-cike\" (Jigsaw Klasik 3×5) " +
                "dalam 48d dengan 15 langkah di GO PAKPAK LEARN!\n\n" +
                "Mainkan sendiri dan rasakan sensasinya! Download sekarang di Play Store:\n" +
                "https://play.google.com/store/apps/details?id=com.gopakpak.learn"
        assertEquals(expectedJigsaw, PuzzleShareHelper.buildShareCaption(jigsawSummary))

        val dummyUri = android.net.Uri.parse("content://com.gopakpak.learn.debug.fileprovider/custom_puzzle_shares/test.png")
        val chooser = PuzzleShareHelper.buildShareChooserIntent(dummyUri, slidingSummary)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(inner)
        assertEquals(Intent.ACTION_SEND, inner?.action)
        assertEquals(expectedSliding, inner?.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun customPhotoPlayExitConfirmationPausesTimerCancelsSafelyAndRecordsAbandonedOnConfirm() {
        val context = composeRule.activity
        val bmp = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.YELLOW) }
        val saved = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmp, 1f, 0f, 0f)!! }
        bmp.recycle()

        val photo = CustomPuzzlePhotoEntity(
            photoId = saved.photoId,
            title = "Uji Keluar Puzzle",
            imagePath = saved.imagePath,
            thumbPath = saved.thumbPath,
            sourceType = "GALLERY",
            defaultMode = "SLIDING",
            defaultCols = 3,
            defaultRows = 3
        )
        val recordedStatuses = mutableListOf<String>()
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 100),
            settings = UserSettingsEntity(soundEnabled = false),
            customPuzzlePhotos = listOf(photo)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarSendiriScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordSession = { _, _, _, _, _, status, _, _, _ ->
                        recordedStatuses.add(status)
                        false to false
                    }
                )
            }
        }

        // Enter Sliding arena
        composeRule.onNodeWithTag("cp_play_${photo.photoId}").performScrollTo().performClick()
        composeRule.onNodeWithTag("cp_launch_start_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_board").fetchSemanticsNodes().isNotEmpty()
        }

        // With 0 active progress, Koleksi exits immediately without dialog and without ABANDONED
        composeRule.onNodeWithTag("cp_exit_collection_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("cp_play_${photo.photoId}").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty())
        assertTrue(recordedStatuses.isEmpty())

        // Re-enter and make 1 legal move
        composeRule.onNodeWithTag("cp_play_${photo.photoId}").performScrollTo().performClick()
        composeRule.onNodeWithTag("cp_launch_start_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("dapat digeser", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("dapat digeser", substring = true))[0]
            .performClick()

        // Wait until timer reaches at least 1d (advance clock cleanly)
        composeRule.mainClock.advanceTimeBy(1_200L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("1d", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Request exit -> dialog appears, timer pauses, no ABANDONED yet
        composeRule.onNodeWithTag("cp_exit_collection_btn").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        assertTrue(recordedStatuses.isEmpty())

        // Even while time passes with dialog open, timer stays paused
        composeRule.mainClock.advanceTimeBy(2_200L)
        composeRule.waitForIdle()

        // Cancel exit ("Lanjutkan") -> stays in arena with timer still at 1d
        composeRule.onNodeWithTag("gpl_exit_confirm_stay").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("gpl_exit_confirm_dialog").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Waktu: 1d", substring = true).assertIsDisplayed()
        assertTrue(recordedStatuses.isEmpty())

        // Open dialog again and Confirm exit ("Keluar") -> leaves arena and records ABANDONED once
        composeRule.onNodeWithTag("cp_exit_collection_btn").performClick()
        composeRule.onNodeWithTag("gpl_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("gpl_exit_confirm_leave").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("cp_play_${photo.photoId}").fetchSemanticsNodes().isNotEmpty() &&
                recordedStatuses.size == 1
        }
        assertEquals(listOf("ABANDONED"), recordedStatuses)

        CustomPuzzleStorage.deletePhotoFiles(saved.imagePath, saved.thumbPath)
    }
}
