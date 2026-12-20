package com.gopakpak.learn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache
import com.gopakpak.learn.ui.components.CountdownTimerAccumulator
import com.gopakpak.learn.ui.components.ElapsedTimerAccumulator
import com.gopakpak.learn.ui.components.GplNoticeToast
import com.gopakpak.learn.ui.components.MonotonicClock
import com.gopakpak.learn.ui.components.rememberIsForeground
import com.gopakpak.learn.ui.theme.GplAppTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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
@Config(sdk = [34])
class GplStage1InfrastructureTest {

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

    private class FakeMonotonicClock(var nowMs: Long = 10_000L) : MonotonicClock {
        override fun elapsedRealtimeMs(): Long = nowMs
    }

    private class TestLifecycleOwner(initial: Lifecycle.State) : LifecycleOwner {
        val registry = LifecycleRegistry(this).apply { currentState = initial }
        override val lifecycle: Lifecycle get() = registry
    }

    @Test
    fun elapsedTimerAccumulatorPreservesSubSecondFractionsAcrossRapidPauses() {
        val clock = FakeMonotonicClock(1_000L)
        val timer = ElapsedTimerAccumulator(clock = clock)

        // Sesi 1: 600ms (< 1 detik) lalu jeda
        timer.setRunning(true)
        clock.nowMs += 600L
        timer.setRunning(false)
        assertEquals(600L, timer.currentElapsedMs())
        assertEquals(0, timer.currentElapsedSeconds())

        // Selama jeda 15 detik di background, waktu tidak bertambah
        clock.nowMs += 15_000L
        assertEquals(600L, timer.currentElapsedMs())

        // Sesi 2: 700ms -> total 1300ms (1 detik)
        timer.setRunning(true)
        clock.nowMs += 700L
        timer.setRunning(false)
        assertEquals(1_300L, timer.currentElapsedMs())
        assertEquals(1, timer.currentElapsedSeconds())

        // Sesi 3: 800ms aktif -> total 2100ms (2 detik)
        timer.setRunning(true)
        clock.nowMs += 800L
        assertEquals(2_100L, timer.currentElapsedMs())
        assertEquals(2, timer.currentElapsedSeconds())

        timer.reset()
        assertEquals(0L, timer.currentElapsedMs())
        assertEquals(0, timer.currentElapsedSeconds())
    }

    @Test
    fun countdownTimerAccumulatorPausesCleanlyInBackgroundAndCountsAccurately() {
        val clock = FakeMonotonicClock(5_000L)
        val countdown = CountdownTimerAccumulator(totalDurationMs = 12_000L, clock = clock)

        countdown.setRunning(true)
        clock.nowMs += 4_500L
        assertEquals(7_500L, countdown.currentRemainingMs())
        assertEquals(8, countdown.currentRemainingSeconds())

        // Masuk background: clock melaju 60 detik, sisa tetap 7.5 detik
        countdown.setRunning(false)
        clock.nowMs += 60_000L
        assertEquals(7_500L, countdown.currentRemainingMs())
        assertFalse(countdown.isExpired())

        // Kembali foreground dan habiskan sisa 7.5 detik
        countdown.setRunning(true)
        clock.nowMs += 7_500L
        assertEquals(0L, countdown.currentRemainingMs())
        assertEquals(0, countdown.currentRemainingSeconds())
        assertTrue(countdown.isExpired())
    }

    @Test
    fun rememberIsForegroundTracksLifecycleStartResumePauseStop() {
        val owner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        var observedForeground = false

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                observedForeground = rememberIsForeground()
            }
        }
        composeRule.waitForIdle()
        assertTrue(observedForeground)

        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        composeRule.waitForIdle()
        assertFalse(observedForeground)

        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        composeRule.waitForIdle()
        assertFalse(observedForeground)

        composeRule.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeRule.waitForIdle()
        assertTrue(observedForeground)
    }

    @Test
    fun puzzleThumbnailCacheCachesDrawableAndLocalFilesAndEvictsLruWithoutRecyclingActiveBitmaps() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val first = runBlocking {
            PuzzleBitmapSlicer.loadDrawableThumbnail(
                resources = context.resources,
                imageRes = R.drawable.img_budaya_sopo_mbelin,
                targetPx = 192
            )
        }
        val second = runBlocking {
            PuzzleBitmapSlicer.loadDrawableThumbnail(
                resources = context.resources,
                imageRes = R.drawable.img_budaya_sopo_mbelin,
                targetPx = 192
            )
        }
        assertNotNull(first)
        assertSame("Second call should hit in-memory LRU cache", first, second)

        val tempFile = File(context.cacheDir, "stage1_thumb_test.jpg")
        val raw = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        try {
            FileOutputStream(tempFile).use { raw.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            val local1 = runBlocking { PuzzleBitmapSlicer.loadLocalThumbnail(tempFile.absolutePath, targetPx = 128) }
            val local2 = runBlocking { PuzzleBitmapSlicer.loadLocalThumbnail(tempFile.absolutePath, targetPx = 128) }
            assertNotNull(local1)
            assertSame(local1, local2)

            PuzzleThumbnailCache.invalidatePrefix("file:${tempFile.absolutePath}")
            assertNull(PuzzleThumbnailCache.get("file:${tempFile.absolutePath}:${tempFile.lastModified()}:128"))
        } finally {
            raw.recycle()
            tempFile.delete()
        }

        // Uji kapasitas LRU: 192x192 ARGB_8888 = 144 KB; batas 200 KB hanya muat 1 entry.
        PuzzleThumbnailCache.resetWithMaxSizeKbForTest(maxSizeKb = 200)
        val bmpA = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val bmpB = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        PuzzleThumbnailCache.put("k1", bmpA.asImageBitmap())
        PuzzleThumbnailCache.put("k2", bmpB.asImageBitmap())
        assertNull(PuzzleThumbnailCache.get("k1"))
        assertNotNull(PuzzleThumbnailCache.get("k2"))
        // Evicted bitmap tidak boleh di-recycle secara paksa oleh cache.
        assertFalse(bmpA.isRecycled)
        bmpA.recycle()
        bmpB.recycle()
    }

    @Test
    fun gplNoticeToastRendersWithStandardTagAndAutoDismisses() {
        var message by mutableStateOf<String?>("Pesan uji Tahap 1")
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                Box {
                    GplNoticeToast(
                        message = message,
                        testTag = "pz_notice_banner",
                        onDismiss = { message = null },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("pz_notice_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("pz_notice_banner").assertTextEquals("Pesan uji Tahap 1")

        composeRule.mainClock.advanceTimeBy(2300L)
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("pz_notice_banner").fetchSemanticsNodes().size)
    }
}
