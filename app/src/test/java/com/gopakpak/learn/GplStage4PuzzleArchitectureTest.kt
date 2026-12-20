package com.gopakpak.learn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleShareHelper
import com.gopakpak.learn.puzzle.PuzzleShareSummary
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarSendiriScreen
import com.gopakpak.learn.ui.screens.SlidingPuzzleBoard
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xxhdpi")
class GplStage4PuzzleArchitectureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        PuzzleThumbnailCache.restoreDefaultCapacityForTest()
    }

    @After
    fun tearDown() {
        PuzzleThumbnailCache.restoreDefaultCapacityForTest()
    }

    @Test
    fun game5StopwatchPreservesSubSecondFractionsAcrossShortBackgroundPauses() {
        val fakeLifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val lifecycle: Lifecycle get() = registry
        }
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Stopwatch", coins = 50),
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

        // Sesi 1: 600ms aktif (<1s), lalu jeda background -> Waktu masih 0s
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Waktu: 0s", substring = true).assertIsDisplayed()

        composeRule.runOnUiThread {
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(3_000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Waktu: 0s", substring = true).assertIsDisplayed()

        // Sesi 2: Kembali ke foreground dan jalankan 500ms -> total 1.1s => harus tampil 1s (sub-detik tidak terbuang)
        composeRule.runOnUiThread {
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            fakeLifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Waktu: 1s", substring = true).assertIsDisplayed()
    }

    @Test
    fun game7CustomPuzzleStopwatchPreservesSubSecondFractionsAcrossPreviewPause() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
        val saved = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmp, 1f, 0f, 0f)!! }
        bmp.recycle()

        try {
            val photo = CustomPuzzlePhotoEntity(
                photoId = saved.photoId,
                title = "Sopo Mbelin Mini",
                imagePath = saved.imagePath,
                thumbPath = saved.thumbPath,
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 3,
                defaultRows = 3
            )
            val state = GplUiState(
                profile = LearnerProfileEntity(coins = 50),
                settings = UserSettingsEntity(soundEnabled = false),
                customPuzzlePhotos = listOf(photo)
            )
            composeRule.setContent {
                GplAppTheme(darkTheme = false) {
                    PuzzleGambarSendiriScreen(
                        uiState = state,
                        onPlaySfx = {},
                        onSpendCoins = { _, _ -> true }
                    )
                }
            }

            composeRule.onNodeWithTag("cp_play_${photo.photoId}").performScrollTo().performClick()
            composeRule.onNodeWithTag("cp_launch_start_btn").performClick()
            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
            }

            // Sesi 1: 600ms aktif
            composeRule.mainClock.advanceTimeBy(600L)
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Waktu: 0d", substring = true).performScrollTo().assertIsDisplayed()

            // Buka Intip Asli -> timer terjeda meskipun waktu berlalu
            composeRule.onNodeWithText("Intip Asli").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(2_500L)
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Tutup").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Waktu: 0d", substring = true).performScrollTo().assertIsDisplayed()

            // Sesi 2: 500ms lagi -> total 1.1s => tampil 1d
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Waktu: 1d", substring = true).performScrollTo().assertIsDisplayed()
        } finally {
            CustomPuzzleStorage.deletePhotoFiles(saved.imagePath, saved.thumbPath)
        }
    }

    @Test
    fun game5PromptsExitConfirmationWhenPaidHintActiveEvenAtZeroMoves() {
        var spendCount = 0
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "HintGuard", coins = 100),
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

        // Sliding mode: beli hint pada moves == 0 -> keluar harus minta konfirmasi
        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            spendCount == 1 && composeRule.onAllNodesWithTag("pz_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_exit_stage_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("pz_exit_confirm_leave").performClick()
        composeRule.waitForIdle()

        // Jigsaw mode: beli hint pada moves == 0 -> keluar juga harus minta konfirmasi
        composeRule.onNodeWithTag("pz_mode_jigsaw").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_level_1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            spendCount == 2 && composeRule.onAllNodesWithTag("jg_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pz_exit_stage_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("pz_exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("pz_exit_confirm_stay").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("jg_board").assertIsDisplayed()
    }

    @Test
    fun customPuzzleHubUsesSharedThumbnailCacheAndInvalidatesOnDelete() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val saved = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmp, 1f, 0f, 0f)!! }
        bmp.recycle()

        val thumbFile = File(saved.thumbPath)
        val cacheKey = "file:${thumbFile.absolutePath}:${thumbFile.lastModified()}:256"

        try {
            val photo = CustomPuzzlePhotoEntity(
                photoId = saved.photoId,
                title = "Cache Foto",
                imagePath = saved.imagePath,
                thumbPath = saved.thumbPath,
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 3,
                defaultRows = 3
            )
            var currentPhotos by mutableStateOf(listOf(photo))
            composeRule.setContent {
                GplAppTheme(darkTheme = false) {
                    PuzzleGambarSendiriScreen(
                        uiState = GplUiState(
                            settings = UserSettingsEntity(soundEnabled = false),
                            customPuzzlePhotos = currentPhotos
                        ),
                        onPlaySfx = {},
                        onSpendCoins = { _, _ -> true },
                        onDeletePhoto = { deletedId ->
                            currentPhotos = currentPhotos.filterNot { it.photoId == deletedId }
                        }
                    )
                }
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                PuzzleThumbnailCache.get(cacheKey) != null
            }
            assertNotNull(PuzzleThumbnailCache.get(cacheKey))

            composeRule.onNodeWithTag("cp_delete_${photo.photoId}").performScrollTo().performClick()
            composeRule.onNodeWithTag("cp_confirm_delete_btn").performClick()
            composeRule.waitForIdle()

            assertNull(PuzzleThumbnailCache.get(cacheKey))
        } finally {
            CustomPuzzleStorage.deletePhotoFiles(saved.imagePath, saved.thumbPath)
        }
    }

    @Test
    fun slidingBoardSwipeThresholdScalesWithDensityAndIgnoresSmallSub16DpDrag() {
        val moves = mutableListOf<Int>()
        val emptyTiles = List(9) { Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).asImageBitmap() }
        val boardState = listOf(0, 1, 2, 3, 4, 5, 6, -1, 7)

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 3f, fontScale = 1f)) {
                GplAppTheme(darkTheme = false) {
                    var board by remember { mutableStateOf(boardState) }
                    Box(modifier = Modifier.width(300.dp)) {
                        SlidingPuzzleBoard(
                            board = board,
                            cols = 3,
                            rows = 3,
                            tiles = emptyTiles,
                            showNumbers = true,
                            hintedMove = null,
                            onMoveTile = { pos ->
                                moves.add(pos)
                                val next = board.toMutableList()
                                val empty = next.indexOf(-1)
                                next[empty] = next[pos]
                                next[pos] = -1
                                board = next
                            }
                        )
                    }
                }
            }
        }

        // Density = 3f => 16.dp = 48px, Android touchSlop ~24px.
        // Geser 52px total -> drag efektif ~28px (> 18px lama, namun < 48px ambang 16.dp) -> TIDAK boleh pindah.
        composeRule.onNodeWithTag("pz_tile_8").performTouchInput {
            swipeLeft(startX = center.x + 26f, endX = center.x - 26f, durationMillis = 120)
        }
        composeRule.waitForIdle()
        assertTrue("Geser di bawah 16.dp pada xxhdpi tidak boleh menggerakkan ubin", moves.isEmpty())

        // Geser 140px total -> drag efektif ~116px (> 48px) -> ubin di posisi 8 HARUS berpindah.
        composeRule.onNodeWithTag("pz_tile_8").performTouchInput {
            swipeLeft(startX = center.x + 70f, endX = center.x - 70f, durationMillis = 160)
        }
        composeRule.waitForIdle()
        assertEquals(listOf(8), moves)
    }

    @Test
    fun puzzleShareHelperDownsamplesLargeSourceImageSafely() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val largeFile = File(context.cacheDir, "test_large_share_${System.currentTimeMillis()}.png")
        try {
            val largeBmp = Bitmap.createBitmap(2400, 2400, Bitmap.Config.ARGB_8888)
            largeBmp.eraseColor(Color.RED)
            FileOutputStream(largeFile).use { out ->
                largeBmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            largeBmp.recycle()

            val decoded = PuzzleShareHelper.decodeBoundedBitmap(largeFile.absolutePath, reqSizePx = 900)
            assertNotNull(decoded)
            assertEquals(1200, decoded!!.width)
            assertEquals(1200, decoded.height)
            decoded.recycle()

            val card = PuzzleShareHelper.renderShareCardBitmap(
                PuzzleShareSummary(
                    photoTitle = "Danau Toba Pakpak",
                    imagePath = largeFile.absolutePath,
                    modeLabel = "Sliding Puzzle",
                    gridLabel = "3×3",
                    elapsedSeconds = 42,
                    moves = 19,
                    stars = 3,
                    isNewBestTime = true,
                    isNewBestMoves = false
                )
            )
            assertEquals(1080, card.width)
            assertEquals(1320, card.height)
            card.recycle()
        } finally {
            largeFile.delete()
        }
    }
}
