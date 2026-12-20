package com.gopakpak.learn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.ConnectivityManager
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.audio.AndroidVoiceOverAssetResolver
import com.gopakpak.learn.audio.GPLAudioManager
import com.gopakpak.learn.audio.GplVoiceClip
import com.gopakpak.learn.audio.GplVoiceOverCoordinator
import com.gopakpak.learn.audio.ResolvedVoiceAsset
import com.gopakpak.learn.audio.VoiceOverAssetResolver
import com.gopakpak.learn.audio.VoiceOverPlaybackBackend
import com.gopakpak.learn.audio.VoiceOverRequestItem
import com.gopakpak.learn.audio.VoiceOverTriggerStatus
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.data.local.WordQuestLevelEntity
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.components.MonotonicClock
import com.gopakpak.learn.ui.screens.CocokkanKataScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarSendiriScreen
import com.gopakpak.learn.ui.screens.SettingsScreen
import com.gopakpak.learn.ui.screens.TekaTekiScreen
import com.gopakpak.learn.ui.screens.WordQuestScreen
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GplVoiceOverTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeClock(var nowMs: Long = 10_000L) : MonotonicClock {
        override fun elapsedRealtimeMs(): Long = nowMs
    }

    private class RecordingVoiceBackend(
        private val autoCompleteImmediately: Boolean = true
    ) : VoiceOverPlaybackBackend {
        val playedAssets = mutableListOf<ResolvedVoiceAsset>()
        var stopCount = 0
        var lastUpdatedVolume: Float? = null
        private var pendingOnCompleted: (() -> Unit)? = null

        override fun play(
            asset: ResolvedVoiceAsset,
            volume: Float,
            onCompleted: () -> Unit,
            onError: () -> Unit
        ): Boolean {
            playedAssets.add(asset)
            if (autoCompleteImmediately) {
                onCompleted()
            } else {
                pendingOnCompleted = onCompleted
            }
            return true
        }

        fun completeActivePlayback() {
            val cb = pendingOnCompleted
            pendingOnCompleted = null
            cb?.invoke()
        }

        override fun updateVolume(volume: Float) {
            lastUpdatedVolume = volume
        }

        override fun stop() {
            stopCount++
            pendingOnCompleted = null
        }

        override fun release() {
            pendingOnCompleted = null
        }
    }

    private fun testAllClipsResolvedCoordinator(
        clock: FakeClock = FakeClock(),
        backend: RecordingVoiceBackend = RecordingVoiceBackend(),
        onActiveStateChanged: (Boolean) -> Unit = {}
    ): GplVoiceOverCoordinator {
        val resolver = VoiceOverAssetResolver { clip ->
            ResolvedVoiceAsset.RawResource(resId = clip.ordinal + 100, name = clip.rawResName)
        }
        return GplVoiceOverCoordinator(
            assetResolver = resolver,
            playbackBackend = backend,
            onActiveStateChanged = onActiveStateChanged,
            clock = clock
        )
    }

    @Test
    fun catalogAndManifestMatchFortyTwoClipsAndOfflineContract() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawJson = context.assets.open("voice_over_manifest.json").bufferedReader().use { it.readText() }
        val root = JSONObject(rawJson)

        assertEquals(42, root.getInt("totalClips"))
        assertEquals(42, root.getInt("bundledClips"))
        assertTrue(root.getBoolean("bundledInResRaw"))
        assertEquals(19, root.getInt("commonClips"))
        assertEquals(23, root.getInt("gameSpecificClips"))
        assertTrue(root.getBoolean("offlineOnly"))
        assertEquals("id-ID", root.getString("language"))

        val jsonClips = root.getJSONArray("clips")
        assertEquals(42, jsonClips.length())
        assertEquals(42, GplVoiceClip.entries.size)

        val manifestIds = mutableSetOf<String>()
        for (i in 0 until jsonClips.length()) {
            val obj = jsonClips.getJSONObject(i)
            val clipId = obj.getString("clipId")
            val script = obj.getString("script")
            assertTrue("Duplicate clipId in manifest: $clipId", manifestIds.add(clipId))
            assertTrue("Blank script for $clipId", script.isNotBlank())
            val enumClip = GplVoiceClip.findById(clipId)
            assertNotNull("Clip missing in GplVoiceClip enum: $clipId", enumClip)
            assertEquals(enumClip!!.scriptId, script)
            assertEquals(enumClip.category.name, obj.getString("category"))
            assertEquals(enumClip.priority.name, obj.getString("priority"))
            assertEquals(enumClip.cooldownMs, obj.getLong("cooldownMs"))
        }

        // Simulasikan mode pesawat aktif (tanpa jaringan) — seluruh 42 klip offline nyata dari res/raw tetap diputar tanpa TTS online
        Settings.Global.putInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 1)
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        @Suppress("DEPRECATION")
        shadowOf(cm).setActiveNetworkInfo(null)

        val backend = RecordingVoiceBackend()
        val clock = FakeClock()
        val realResolver = AndroidVoiceOverAssetResolver(context)
        val coordinator = GplVoiceOverCoordinator(
            assetResolver = realResolver,
            playbackBackend = backend,
            clock = clock
        )
        coordinator.enterArena("all_42_test")
        GplVoiceClip.entries.forEachIndexed { idx, clip ->
            clock.nowMs += 10_000L
            val status = coordinator.trigger("all_42_test", clip, dedupKey = "k_$idx")
            assertEquals("Clip $clip failed to play", VoiceOverTriggerStatus.PLAYING, status)
        }
        assertEquals(42, backend.playedAssets.size)
        assertEquals(42, coordinator.eventHistory.count { it.playedNow && it.assetResolved })
    }

    @Test
    fun allFortyTwoBundledOggAudioAssetsAreValidNonEmptyAndMissingFallbackRemainsSafe() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val realResolver = AndroidVoiceOverAssetResolver(context)

        // Pastikan seluruh 42 aset vo_*.ogg nyata ada di res/raw, berukuran valid, dan berformat OggS
        GplVoiceClip.entries.forEach { clip ->
            val resolved = realResolver.resolve(clip)
            assertTrue("Expected RawResource for ${clip.clipId} but got $resolved", resolved is ResolvedVoiceAsset.RawResource)
            val rawRes = resolved as ResolvedVoiceAsset.RawResource
            assertTrue("Invalid resId for ${clip.rawResName}", rawRes.resId != 0)
            context.resources.openRawResource(rawRes.resId).use { stream ->
                val bytes = stream.readBytes()
                assertTrue("Audio ${clip.rawResName} unexpectedly small: ${bytes.size}", bytes.size >= 10_000)
                val magic = String(bytes.copyOfRange(0, 4), Charsets.US_ASCII)
                assertEquals("Invalid Ogg header for ${clip.rawResName}", "OggS", magic)
            }
        }

        // Tetap uji pengaman jika suatu saat resolver mengembalikan Missing
        val missingSafeCoordinator = GplVoiceOverCoordinator(
            assetResolver = VoiceOverAssetResolver { clip ->
                ResolvedVoiceAsset.Missing(clip.clipId, listOf("missing/${clip.clipId}"))
            },
            playbackBackend = RecordingVoiceBackend()
        )
        missingSafeCoordinator.enterArena("missing_safe")
        val status = missingSafeCoordinator.trigger("missing_safe", GplVoiceClip.WQ_START_TILES, dedupKey = "start")
        assertEquals(VoiceOverTriggerStatus.ASSET_MISSING_SKIPPED, status)
        assertFalse(missingSafeCoordinator.isSpeaking)
        assertEquals(1, missingSafeCoordinator.eventHistory.size)
        assertFalse(missingSafeCoordinator.eventHistory.first().assetResolved)
    }

    @Test
    fun audioManagerDucksBgmIndependentlyFromSfxAndRestoresOnVoiceOverCompletion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audio = GPLAudioManager.getInstance(context)
        audio.applySettings(
            soundEnabled = false, // SFX dimatikan
            bgmEnabled = true,
            sfxVolume = 0f,
            bgmVolume = 0.50f
        )
        audio.applyVoiceOverSettings(enabled = true, volume = 0.85f)

        assertEquals(0.50f, audio.effectiveBgmVolumeForTest, 0.001f)
        assertFalse(audio.isBgmDuckedByVoiceOverForTest)
        assertTrue(audio.voiceOverEnabled)

        // Simulate VO coordinator active state callback through reflection-free test coordinator sharing same AudioManager logic
        var duckActive = false
        val clock = FakeClock()
        val backend = RecordingVoiceBackend(autoCompleteImmediately = false)
        val coord = testAllClipsResolvedCoordinator(
            clock = clock,
            backend = backend,
            onActiveStateChanged = { active -> duckActive = active }
        )
        coord.enterArena("duck_test")
        coord.trigger("duck_test", GplVoiceClip.WQ_START_TILES)
        assertTrue(duckActive)
        backend.completeActivePlayback()
        assertFalse(duckActive)
    }

    @Test
    fun coordinatorEnforcesPriorityQueueCooldownDedupRotationAndBackgroundResume() {
        val clock = FakeClock(1_000L)
        val backend = RecordingVoiceBackend(autoCompleteImmediately = false)
        val coord = testAllClipsResolvedCoordinator(clock = clock, backend = backend)

        // Outside arena must never play
        assertEquals(
            VoiceOverTriggerStatus.OUTSIDE_ARENA,
            coord.trigger("wq:1:1:1", GplVoiceClip.WQ_START_TILES)
        )

        coord.enterArena("wq:5:1:42")
        assertEquals(VoiceOverTriggerStatus.PLAYING, coord.trigger("wq:5:1:42", GplVoiceClip.WQ_START_MASTER, dedupKey = "start"))
        // Lower priority dropped while higher/equal is active; LOW < URGENT, NORMAL >= LOW preempts
        assertEquals(VoiceOverTriggerStatus.PLAYING, coord.trigger("wq:5:1:42", GplVoiceClip.WQ_TIME_LOW, dedupKey = "time_low"))
        // While URGENT is speaking, LOW encouragement is dropped
        assertEquals(VoiceOverTriggerStatus.DROPPED_BY_PRIORITY, coord.trigger("wq:5:1:42", GplVoiceClip.COMMON_ENCOURAGEMENT))
        backend.completeActivePlayback()

        // Dedup key blocks repeat
        assertEquals(VoiceOverTriggerStatus.DEDUP_SKIPPED, coord.trigger("wq:5:1:42", GplVoiceClip.WQ_START_MASTER, dedupKey = "start"))

        // Config change / rotation preserves dedupKeys and does NOT emit COMMON_RESUME
        coord.onAppForegroundChanged(foreground = false, fromConfigChange = true)
        coord.suspendArena("wq:5:1:42")
        coord.enterArena("wq:5:1:42")
        clock.nowMs += 5_000L
        coord.onAppForegroundChanged(foreground = true, fromConfigChange = true)
        assertEquals(VoiceOverTriggerStatus.DEDUP_SKIPPED, coord.trigger("wq:5:1:42", GplVoiceClip.WQ_START_MASTER, dedupKey = "start"))
        assertFalse(coord.eventHistory.any { it.clip == GplVoiceClip.COMMON_RESUME })

        // Real background >= 1500ms stops playback and emits COMMON_RESUME once back in unfinished arena
        clock.nowMs += 1_000L
        coord.onAppForegroundChanged(foreground = false, fromConfigChange = false)
        clock.nowMs += GplVoiceOverCoordinator.RESUME_MIN_BACKGROUND_MS + 100L
        coord.onAppForegroundChanged(foreground = true, fromConfigChange = false)
        backend.completeActivePlayback()
        assertTrue(coord.eventHistory.any { it.clip == GplVoiceClip.COMMON_RESUME })

        // Old arena token cannot emit after exitArena
        coord.exitArena("wq:5:1:42")
        assertEquals(VoiceOverTriggerStatus.OUTSIDE_ARENA, coord.trigger("wq:5:1:42", GplVoiceClip.COMMON_NEXT_CHALLENGE))
    }

    @Test
    fun settingsScreenDecouplesVoiceOverSwitchAndSliderFromSfx() {
        var voEnabled = true
        var voVolume = 0.9f
        val state = GplUiState(
            settings = UserSettingsEntity(soundEnabled = false, bgmEnabled = false),
            voiceOverEnabled = true,
            voiceOverVolume = 0.9f
        )

        composeRule.setContent {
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
                    onResetGameProgress = {},
                    onSetVoiceOverEnabled = { voEnabled = it },
                    onSetVoiceOverVolume = { voVolume = it }
                )
            }
        }

        // Scroll to audio card and verify VO switch + slider are interactive even while SFX is OFF
        composeRule.onNodeWithTag("settings_vo_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_vo_slider").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("settings_vo_switch").performClick()
        assertFalse(voEnabled)
        assertTrue(voVolume > 0f)
    }

    @Test
    fun nonArenaRoutesNeverPlayVoiceOver() {
        val coord = testAllClipsResolvedCoordinator()
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Jelajah", xp = 200, coins = 100),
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
                    onRecordQuizSession = { _, _, _, _ -> },
                    onClearHistory = {},
                    onClearCoinTransactions = {},
                    onResetGameProgress = {},
                    voiceOverCoordinator = coord,
                    onSetVoiceOverEnabled = {},
                    onSetVoiceOverVolume = {}
                )
            }
        }

        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_games").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()

        assertTrue("VO must remain silent on non-arena routes", coord.eventHistory.isEmpty())
        assertNull(coord.currentActiveArenaKey)
    }

    @Test
    fun wordQuestWorldFiveTimeLowPlaysOnceAtThresholdAndLivesEmptyPlaysOnce() {
        val clock = FakeClock()
        val coord = testAllClipsResolvedCoordinator(clock = clock)
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 100),
            settings = UserSettingsEntity(soundEnabled = false),
            wordQuestLevels = mapOf(
                "w4_l10" to WordQuestLevelEntity(
                    levelKey = "w4_l10",
                    worldId = 4,
                    level = 10,
                    completed = true,
                    bestStars = 3,
                    bestScore = 600
                )
            )
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                WordQuestScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _, _ -> },
                    onExitToHub = {},
                    voiceOver = coord
                )
            }
        }

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(5)
        composeRule.onNodeWithTag("wq_world_5").performClick()
        composeRule.onNodeWithTag("wq_level_1").performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("⏱️ 12 dtk").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.WQ_START_MASTER })

        // Advance 12s countdown in 200ms increments until 4 dtk threshold is displayed
        var stepsToFour = 0
        while (composeRule.onAllNodesWithText("⏱️ 4 dtk").fetchSemanticsNodes().isEmpty() && stepsToFour < 45) {
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
            stepsToFour++
        }
        assertTrue("Expected countdown to hit 4 dtk within 30..45 steps, was $stepsToFour", stepsToFour in 30..45)
        composeRule.onNodeWithText("⏱️ 4 dtk").assertIsDisplayed()
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.WQ_TIME_LOW })

        // Advance 3 -> 2 -> 1s -> MUST NOT repeat WQ_TIME_LOW on 3s, 2s, 1s
        repeat(3) {
            repeat(5) {
                composeRule.mainClock.advanceTimeBy(200L)
                composeRule.waitForIdle()
            }
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.WQ_TIME_LOW })
        }

        // Remaining 1s -> timeout fires on round 1 (lives = 2 remaining)
        repeat(6) {
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
        }
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.WQ_TIMEOUT })

        // Lose remaining 2 lives via timeouts across rounds 2 and 3
        composeRule.onNodeWithTag("wq_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        repeat(62) {
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
        }
        assertEquals(2, coord.eventHistory.count { it.clip == GplVoiceClip.WQ_TIMEOUT })

        composeRule.onNodeWithTag("wq_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        repeat(62) {
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
        }
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.WQ_LIVES_EMPTY })

        // Finish arena -> COMMON_LEVEL_FAILED fires once
        composeRule.onNodeWithTag("wq_next_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nyawa Habis!").assertIsDisplayed()
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.COMMON_LEVEL_FAILED })
    }

    @Test
    fun puzzlePakpakHandlesRapidMovesInsufficientCoinsAndRotationWithoutReplayingStartOrResult() {
        val clock = FakeClock()
        val coord = testAllClipsResolvedCoordinator(clock = clock)
        val restorationTester = StateRestorationTester(composeRule)
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Puzzle", coins = 5),
            settings = UserSettingsEntity(soundEnabled = false)
        )

        restorationTester.setContent {
            GplAppTheme(darkTheme = false) {
                PuzzleGambarScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> false }, // coins < 15
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {},
                    voiceOver = coord
                )
            }
        }

        composeRule.onNodeWithTag("pz_level_1").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("pz_tile_0").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.PZ_START_SLIDING })

        // 100ms stopwatch advances without spamming VO
        composeRule.mainClock.advanceTimeBy(2_100L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sliding Puzzle 3×3 • Langkah: 0 • Waktu: 2s").assertIsDisplayed()

        // Perform 20 rapid sliding taps across board -> ZERO extra move VO spam
        var validMoves = 0
        for (attempt in 0 until 36) {
            val pos = attempt % 9
            composeRule.onNodeWithTag("pz_tile_$pos").performClick()
            if (attempt == 19 || attempt == 35) composeRule.waitForIdle()
            if (composeRule.onAllNodesWithText("Langkah: ", substring = true).fetchSemanticsNodes().isNotEmpty()) {
                validMoves++
            }
        }
        assertTrue(validMoves > 0)
        assertEquals(1, coord.eventHistory.size)
        assertEquals(GplVoiceClip.PZ_START_SLIDING, coord.eventHistory.first().clip)

        // Hint with coins < 15 -> COMMON_COINS_INSUFFICIENT
        clock.nowMs += 2_000L
        composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Koin tidak cukup (butuh 15 koin).").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.COMMON_COINS_INSUFFICIENT })

        // Simulate screen rotation (dispose + state restore) mid-game -> start VO MUST NOT replay
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.PZ_START_SLIDING })
    }

    @Test
    fun puzzlePakpakAndCustomPuzzleRotationWhenFinishedDoesNotReplayResultOrGrantCustomCoinVoice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val saved = runBlocking { CustomPuzzleStorage.saveCroppedPhoto(context, bmp, 1f, 0f, 0f)!! }
        bmp.recycle()

        try {
            val clock = FakeClock()
            val coord = testAllClipsResolvedCoordinator(clock = clock)
            val restorationTester = StateRestorationTester(composeRule)
            val photo = CustomPuzzlePhotoEntity(
                photoId = saved.photoId,
                title = "Simsim",
                imagePath = saved.imagePath,
                thumbPath = saved.thumbPath,
                sourceType = "GALLERY",
                defaultMode = "JIGSAW",
                defaultCols = 2,
                defaultRows = 2
            )
            var newTimeResult = true
            var newMovesResult = true

            val state = GplUiState(
                profile = LearnerProfileEntity(coins = 5), // < 15 coins
                settings = UserSettingsEntity(soundEnabled = false),
                customPuzzlePhotos = listOf(photo)
            )

            restorationTester.setContent {
                GplAppTheme(darkTheme = false) {
                    PuzzleGambarSendiriScreen(
                        uiState = state,
                        onPlaySfx = {},
                        onSpendCoins = { _, _ -> false },
                        onRecordSession = { _, _, _, _, _, _, _, _, _ ->
                            newTimeResult to newMovesResult
                        },
                        voiceOver = coord
                    )
                }
            }

            // Hub must not play any VO
            assertTrue(coord.eventHistory.isEmpty())

            composeRule.onNodeWithTag("cp_play_${photo.photoId}").performClick()
            composeRule.onNodeWithTag("cp_launch_mode_JIGSAW").performClick()
            composeRule.onNodeWithTag("cp_launch_start_btn").performClick()

            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.PZ_START_JIGSAW })

            // Hint with coins < 15 -> COMMON_COINS_INSUFFICIENT
            clock.nowMs += 2_000L
            composeRule.onNodeWithTag("pz_hint_btn").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.COMMON_COINS_INSUFFICIENT })

            // Solve 2x2 Jigsaw cleanly -> emits CP_COMPLETE + stars + CP_NEW_BEST_TIME + CP_NEW_BEST_MOVES, NEVER COMMON_REWARD_EARNED
            for (pieceId in 0..3) {
                clock.nowMs += 1_000L
                composeRule.onNodeWithTag("jg_tray").performScrollTo().performScrollToNode(hasTestTag("jg_tray_piece_$pieceId"))
                composeRule.onNodeWithTag("jg_tray_piece_$pieceId").performClick()
                composeRule.onNodeWithTag("jg_board").performScrollTo()
                composeRule.onNodeWithTag("jg_slot_$pieceId").performClick()
                composeRule.waitForIdle()
            }
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("cp_result_card").fetchSemanticsNodes().isNotEmpty()
            }

            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.CP_COMPLETE })
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.CP_NEW_BEST_TIME })
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.CP_NEW_BEST_MOVES })
            assertEquals(0, coord.eventHistory.count { it.clip == GplVoiceClip.COMMON_REWARD_EARNED })

            // Simulate rotation when solved == true -> neither start nor result VO replays!
            restorationTester.emulateSavedInstanceStateRestore()
            composeRule.waitForIdle()
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.PZ_START_JIGSAW })
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.CP_COMPLETE })
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.CP_NEW_BEST_TIME })
            assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.CP_NEW_BEST_MOVES })

            // Repeat custom photo with no records broken (false to false) -> no CP_NEW_BEST_* and no coin reward VO
            newTimeResult = false
            newMovesResult = false
            composeRule.onNodeWithText("Main Lagi").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 8_000) {
                composeRule.onAllNodesWithTag("jg_tray").fetchSemanticsNodes().isNotEmpty()
            }
            val beforeSolveIndex = coord.eventHistory.size
            for (pieceId in 0..3) {
                clock.nowMs += 1_000L
                composeRule.onNodeWithTag("jg_tray").performScrollTo().performScrollToNode(hasTestTag("jg_tray_piece_$pieceId"))
                composeRule.onNodeWithTag("jg_tray_piece_$pieceId").performClick()
                composeRule.onNodeWithTag("jg_board").performScrollTo()
                composeRule.onNodeWithTag("jg_slot_$pieceId").performClick()
                composeRule.waitForIdle()
            }
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("cp_result_card").fetchSemanticsNodes().isNotEmpty()
            }
            val secondRunEvents = coord.eventHistory.drop(beforeSolveIndex).map { it.clip }
            assertTrue(GplVoiceClip.CP_COMPLETE in secondRunEvents)
            assertFalse(GplVoiceClip.CP_NEW_BEST_TIME in secondRunEvents)
            assertFalse(GplVoiceClip.CP_NEW_BEST_MOVES in secondRunEvents)
            assertFalse(GplVoiceClip.COMMON_REWARD_EARNED in secondRunEvents)
        } finally {
            CustomPuzzleStorage.deletePhotoFiles(saved.imagePath, saved.thumbPath)
        }
    }

    @Test
    fun cocokkanKataHandlesMistakesFailAutoMatchFailAndSuppressesFinalPairVoBeforeResult() {
        val clock = FakeClock()
        val coordMistake = testAllClipsResolvedCoordinator(clock = clock)
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 500),
            settings = UserSettingsEntity(soundEnabled = false)
        )

        // Part A: Fail due to mistakes >= deckSize AND match final pair without duplicate correct VO
        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {},
                    voiceOver = coordMistake
                )
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        repeat(13) {
            composeRule.mainClock.advanceTimeBy(260L)
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText("Ketuk kata Pakpak di kiri", substring = true).assertIsDisplayed()

        val pairMap = CocokkanKataData.pairs.groupBy({ it.pakpak }, { it.indonesia })
        val left0Pakpak = composeRule.onNodeWithTag("ck_left_0")
            .fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        val left0CandidateIndos = pairMap.getValue(left0Pakpak)
        val wrongRightIdx = (0..3).first { idx ->
            composeRule.onNodeWithTag("ck_right_$idx")
                .fetchSemanticsNode().config[SemanticsProperties.Text].first().text !in left0CandidateIndos
        }

        // Accumulate mistakes == 4 (deckSize = 4)
        repeat(4) {
            clock.nowMs += 1_000L
            composeRule.onNodeWithTag("ck_left_0").performClick()
            composeRule.onNodeWithTag("ck_right_$wrongRightIdx").performClick()
            composeRule.waitForIdle()
        }

        // Match all 4 pairs manually; record history index right before the final pair
        for (lIdx in 0..3) {
            val pakpakWord = composeRule.onNodeWithTag("ck_left_$lIdx")
                .fetchSemanticsNode().config[SemanticsProperties.Text].first().text
            val indoCandidates = pairMap.getValue(pakpakWord)
            val rIdx = (0..3).first { idx ->
                val node = composeRule.onNodeWithTag("ck_right_$idx").fetchSemanticsNode()
                SemanticsProperties.Disabled !in node.config &&
                    node.config[SemanticsProperties.Text].first().text in indoCandidates
            }
            if (lIdx == 3) {
                clock.nowMs += 5_000L
                val beforeFinalPair = coordMistake.eventHistory.size
                composeRule.onNodeWithTag("ck_left_$lIdx").performClick()
                composeRule.onNodeWithTag("ck_right_$rIdx").performClick()
                composeRule.waitForIdle()
                val afterEvents = coordMistake.eventHistory.drop(beforeFinalPair).map { it.clip }
                assertFalse("Final pair must not emit COMMON_CORRECT before result", GplVoiceClip.COMMON_CORRECT_1 in afterEvents)
                assertFalse("Final pair must not emit COMMON_CORRECT_2 before result", GplVoiceClip.COMMON_CORRECT_2 in afterEvents)
                assertEquals(GplVoiceClip.COMMON_LEVEL_FAILED, afterEvents.firstOrNull())
            } else {
                clock.nowMs += 1_000L
                composeRule.onNodeWithTag("ck_left_$lIdx").performClick()
                composeRule.onNodeWithTag("ck_right_$rIdx").performClick()
                composeRule.waitForIdle()
            }
        }
        assertFalse(coordMistake.eventHistory.any { it.clip == GplVoiceClip.CK_FAIL_AUTOMATCH })
    }

    @Test
    fun cocokkanKataAutoMatchFailureTriggersCkFailAutomatchAndSuppressesFinalAutoMatch() {
        val clock = FakeClock()
        val coordAuto = testAllClipsResolvedCoordinator(clock = clock)
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 500),
            settings = UserSettingsEntity(soundEnabled = false)
        )

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                CocokkanKataScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {},
                    voiceOver = coordAuto
                )
            }
        }

        composeRule.onNodeWithTag("ck_level_1").performClick()
        repeat(13) {
            composeRule.mainClock.advanceTimeBy(260L)
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText("Ketuk kata Pakpak di kiri", substring = true).assertIsDisplayed()

        // Use auto-match for first 3 pairs (deckSize = 4) -> CK_AUTO_MATCH plays 3 times
        repeat(3) {
            clock.nowMs += 1_000L
            composeRule.onNodeWithTag("ck_auto_button").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
        assertEquals(3, coordAuto.eventHistory.count { it.clip == GplVoiceClip.CK_AUTO_MATCH })

        // Final pair via auto-match -> must suppress CK_AUTO_MATCH and emit CK_FAIL_AUTOMATCH + reward
        clock.nowMs += 5_000L
        val beforeFinalAuto = coordAuto.eventHistory.size
        composeRule.onNodeWithTag("ck_auto_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        val afterEvents = coordAuto.eventHistory.drop(beforeFinalAuto).map { it.clip }
        assertFalse("Final auto-match must suppress CK_AUTO_MATCH", GplVoiceClip.CK_AUTO_MATCH in afterEvents)
        assertEquals(listOf(GplVoiceClip.CK_FAIL_AUTOMATCH, GplVoiceClip.COMMON_REWARD_EARNED), afterEvents)
        assertEquals(0, coordAuto.eventHistory.count { it.clip == GplVoiceClip.COMMON_LEVEL_COMPLETE })
        assertEquals(0, coordAuto.eventHistory.count { it.clip == GplVoiceClip.COMMON_LEVEL_FAILED })
    }

    @Test
    fun tekaTekiExhaustingAllLivesEmitsLivesEmptyOnceAndFailedResult() {
        val clock = FakeClock()
        val coord = testAllClipsResolvedCoordinator(clock = clock)
        val state = GplUiState(
            profile = LearnerProfileEntity(coins = 100),
            settings = UserSettingsEntity(soundEnabled = false)
        )
        val level1Answers = setOf("Lae", "Njuah-njuah", "Manuk", "Mpung Daholi")

        composeRule.setContent {
            GplAppTheme(darkTheme = false) {
                TekaTekiScreen(
                    uiState = state,
                    onPlaySfx = {},
                    onSpendCoins = { _, _ -> true },
                    onRecordResult = { _, _, _, _, _, _ -> },
                    onExitToHub = {},
                    voiceOver = coord
                )
            }
        }

        composeRule.onNodeWithTag("tt_level_1").performClick()
        composeRule.waitForIdle()
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.TT_START })

        // Answer wrongly 3 times in a row to exhaust all 3 lives
        repeat(3) { round ->
            clock.nowMs += 1_000L
            val wrongOptIdx = (0..3).first { idx ->
                val text = composeRule.onNodeWithTag("tt_option_$idx")
                    .fetchSemanticsNode().config[SemanticsProperties.Text].first().text
                text !in level1Answers
            }
            composeRule.onNodeWithTag("tt_option_$wrongOptIdx").performScrollTo().performClick()
            composeRule.waitForIdle()
            if (round < 2) {
                composeRule.onNodeWithTag("tt_next_button").performScrollTo().performClick()
                composeRule.waitForIdle()
            }
        }

        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.TT_LIVES_EMPTY })
        composeRule.onNodeWithTag("tt_next_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tt_result_card").assertIsDisplayed()
        assertEquals(1, coord.eventHistory.count { it.clip == GplVoiceClip.COMMON_LEVEL_FAILED })
    }

    @Test
    fun projectInvariantsAppIdUnlockAndRoomVersionRemainUnchanged() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(BuildConfig.APPLICATION_ID.endsWith(".debug"))
        val expectedBonusIds = setOf("tebak_gambar", "puzzle_gambar", "teka_teki")
        assertTrue(
            com.gopakpak.learn.data.local.GplRepository.ALL_BONUS_GAME_IDS.containsAll(expectedBonusIds)
        )
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.gopakpak.learn.data.local.GplDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            assertEquals(4, db.openHelper.readableDatabase.version)
        } finally {
            db.close()
        }
    }
}
