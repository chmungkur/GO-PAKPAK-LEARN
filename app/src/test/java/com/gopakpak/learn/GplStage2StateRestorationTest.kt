package com.gopakpak.learn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.puzzle.JigsawPuzzleEngine
import com.gopakpak.learn.ui.screens.CocokkanKataScreen
import com.gopakpak.learn.ui.screens.CustomPhotoCropEditor
import com.gopakpak.learn.ui.screens.JigsawPlayCard
import com.gopakpak.learn.ui.screens.PuzzlePlayMode
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplStage2StateRestorationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun readNodeText(tag: String): String {
        val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
        return node.config[SemanticsProperties.Text].joinToString("") { it.text }
    }

    @Test
    fun cocokkanKataPreservesExactDeckAndMatchedProgressAcrossStateRestoration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CocokkanKataDeckManager.clearHistory(context)

        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Uji", coins = 200),
            settings = UserSettingsEntity(soundEnabled = false)
        )

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {}
                )
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(4000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ketuk kata Pakpak di kiri", substring = true).performScrollTo().assertIsDisplayed()

        val leftBefore = (0..3).map { readNodeText("ck_left_$it") }
        val rightBefore = (0..3).map { readNodeText("ck_right_$it") }
        assertTrue(leftBefore.all { it.isNotBlank() })
        assertTrue(rightBefore.all { it.isNotBlank() })
        leftBefore.forEachIndexed { idx, pakpak ->
            val matching = CocokkanKataData.pairs.firstOrNull { it.pakpak == pakpak }
            assertNotNull("Expected deck item '$pakpak' to exist in CocokkanKataData", matching)
            assertFalse(
                "Deck should not include identical pakpak/indonesia pair at index $idx",
                matching!!.pakpak.trim().equals(matching.indonesia.trim(), ignoreCase = true)
            )
        }

        // Cocokkan pasangan pertama (ck_left_0) dengan padanan kanannya
        val targetIndo = CocokkanKataData.pairs.first { it.pakpak == leftBefore[0] }.indonesia
        val rightMatchIdx = rightBefore.indexOf(targetIndo)
        assertTrue("Expected '$targetIndo' in right column", rightMatchIdx >= 0)

        composeRule.onNodeWithTag("ck_left_0").performScrollTo().performClick()
        composeRule.onNodeWithText("ketuk padanan Indonesianya", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ck_right_$rightMatchIdx").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ck_left_0").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("ck_right_$rightMatchIdx").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("125", substring = true).performScrollTo().assertIsDisplayed()

        val prefs = context.getSharedPreferences("gpl_cocokkan_kata_v1", Context.MODE_PRIVATE)
        val usedBeforeRestore = prefs.getStringSet("used_pair_keys_v2", emptySet())?.toSet() ?: emptySet()
        assertEquals(4, usedBeforeRestore.size)

        // Simulasikan Activity recreation / rotasi layar
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        val leftAfter = (0..3).map { readNodeText("ck_left_$it") }
        val rightAfter = (0..3).map { readNodeText("ck_right_$it") }
        assertEquals("Left deck must remain identical across restoration", leftBefore, leftAfter)
        assertEquals("Right shuffled column must remain identical across restoration", rightBefore, rightAfter)

        val usedAfterRestore = prefs.getStringSet("used_pair_keys_v2", emptySet())?.toSet() ?: emptySet()
        assertEquals("DeckManager history must not be re-consumed on restoration", usedBeforeRestore, usedAfterRestore)

        // Progres pasangan yang sudah cocok dan skor tetap dipertahankan
        composeRule.onNodeWithTag("ck_left_0").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("ck_right_$rightMatchIdx").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("125", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun jigsawPlayCardPreservesPaidHintAcrossStateRestorationAndClearsOnReshuffle() {
        val restorationTester = StateRestorationTester(composeRule)
        val raw = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val assets = runBlocking {
            JigsawPuzzleEngine.sliceBitmapToJigsaw(raw, cols = 2, rows = 2, seed = 17, targetBoardPx = 240)
        }
        raw.recycle()

        var slots by mutableStateOf<List<Int?>>(listOf(null, null, null, null))
        var tray by mutableStateOf(listOf(2, 0, 3, 1))
        var spendCount = 0

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    JigsawPlayCard(
                        cols = 2,
                        rows = 2,
                        slots = slots,
                        tray = tray,
                        assets = assets,
                        showNumbers = true,
                        onToggleNumbers = {},
                        onShowPreview = {},
                        onReshuffle = {
                            slots = listOf(null, null, null, null)
                            tray = listOf(1, 3, 0, 2)
                        },
                        onPlaceResult = { _, _, _ -> },
                        onSpendCoins = { _, _ ->
                            spendCount++
                            true
                        },
                        onEarnCoins = { _, _ -> },
                        onPlaySfx = {},
                        onNotice = {},
                        solved = false,
                        sessionKey = "stage2_jigsaw_test"
                    )
                }
            }
        }

        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("jg_hint_banner").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, spendCount)
        composeRule.onNodeWithText("Pasangan Sudah Disorot").performScrollTo().assertIsDisplayed()

        // Rotasi / recreate -> hint berbayar tidak boleh hilang atau menarik koin lagi
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("jg_hint_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Pasangan Sudah Disorot").performScrollTo().assertIsDisplayed()
        assertEquals(1, spendCount)

        // Acak ulang papan -> hint harus otomatis bersih
        composeRule.onNodeWithTag("pz_reshuffle_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("jg_hint_banner").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().assertIsEnabled()
    }

    @Test
    fun customPhotoCropEditorRestoresAllInputsAndReloadsStagedBitmapSafelyAcrossRestoration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val srcFile = File(context.cacheDir, "stage2_crop_source_test.jpg")
        val bmp = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
        var stagedPath: String? = null
        var savedFiles: com.gopakpak.learn.puzzle.SavedCustomPhotoFiles? = null

        try {
            FileOutputStream(srcFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            bmp.recycle()

            val nonNullStagedPath = runBlocking { CustomPuzzleStorage.stageUriForEditor(context, Uri.fromFile(srcFile)) }
            assertNotNull("Staged editor file should be created in cacheDir", nonNullStagedPath)
            stagedPath = nonNullStagedPath
            assertTrue(File(nonNullStagedPath!!).exists())

            val restorationTester = StateRestorationTester(composeRule)
            var capturedTitle: String? = null
            var capturedMode: PuzzlePlayMode? = null
            var capturedCols: Int? = null
            var capturedRows: Int? = null

            restorationTester.setContent {
                GplAppTheme(darkTheme = false) {
                    CustomPhotoCropEditor(
                        stagedImagePath = nonNullStagedPath,
                        sourceType = "GALLERY",
                        defaultTitle = "Foto Puzzle #1",
                        onPlaySfx = {},
                        onCancel = {},
                        onSave = { title, mode, cols, rows, zoom, panX, panY, _, _ ->
                            capturedTitle = title
                            capturedMode = mode
                            capturedCols = cols
                            capturedRows = rows
                            savedFiles = runBlocking {
                                CustomPuzzleStorage.saveCroppedPhotoFromPath(
                                    context = context,
                                    stagedFilePath = nonNullStagedPath,
                                    zoom = zoom,
                                    panXFraction = panX,
                                    panYFraction = panY
                                )
                            }
                        }
                    )
                }
            }

            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodesWithTag("cp_save_only_btn").fetchSemanticsNodes().isNotEmpty() &&
                    runCatching {
                        composeRule.onNodeWithTag("cp_save_only_btn").assertIsEnabled()
                        true
                    }.getOrDefault(false)
            }

            composeRule.onNodeWithTag("cp_title_input").performScrollTo().performTextReplacement("Danau Toba Senja")
            composeRule.onNodeWithText(PuzzlePlayMode.JIGSAW.label).performScrollTo().performClick()
            composeRule.onNodeWithText("Kustom").performScrollTo().performClick()
            composeRule.onAllNodesWithText("+")[0].performScrollTo().performClick()
            composeRule.onNodeWithText("Ukuran Papan (4×3):").performScrollTo().assertIsDisplayed()

            // Simulasikan rotasi / recreate (bitmap lama di-dispose & di-recycle, UI baru re-decode dari stagedPath)
            restorationTester.emulateSavedInstanceStateRestore()

            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithTag("cp_save_only_btn").assertIsEnabled()
                    true
                }.getOrDefault(false)
            }

            composeRule.onNodeWithText("Danau Toba Senja").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Ukuran Papan (4×3):").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Kolom: 4").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithTag("cp_save_only_btn").performScrollTo().performClick()
            composeRule.waitForIdle()

            assertEquals("Danau Toba Senja", capturedTitle)
            assertEquals(PuzzlePlayMode.JIGSAW, capturedMode)
            assertEquals(4, capturedCols)
            assertEquals(3, capturedRows)
            assertNotNull("Cropped photo save from staged file must succeed after restoration", savedFiles)
            assertTrue(File(savedFiles!!.imagePath).exists())
            assertTrue(File(savedFiles!!.thumbPath).exists())
        } finally {
            CustomPuzzleStorage.deleteStagedEditorFile(stagedPath)
            savedFiles?.let { CustomPuzzleStorage.deletePhotoFiles(it.imagePath, it.thumbPath) }
            srcFile.delete()
        }
    }
}
