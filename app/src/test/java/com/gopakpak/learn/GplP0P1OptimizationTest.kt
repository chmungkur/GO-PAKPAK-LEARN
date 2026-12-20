package com.gopakpak.learn

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.LegacyMigrationHelper
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GplP0P1OptimizationTest {

    private lateinit var context: Context
    private lateinit var db: GplDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GplDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        LegacyMigrationHelper.onBeforeCommitHookForTest = null
        GplRepository.getInstance(context).onBeforeRecordCommitHookForTest = null
        PuzzleThumbnailCache.clear()
        db.close()
    }

    @Test
    fun legacyMigrationHelperRollsBackAtomicallyAndRecoversOnRetry() = runBlocking {
        // Seed legacy preferences (including history & empty global coins so welcome bonus triggers cleanly)
        context.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE).edit()
            .clear()
            .commit()
        context.getSharedPreferences("gpl_features_v1", Context.MODE_PRIVATE).edit()
            .putString("profile_name", "Pertaki Pakpak")
            .putString("profile_avatar", "🦅")
            .putStringSet("favorites", setOf("u:1", "umpama:2"))
            .commit()
        GPLStore.addHistory(context, "Belajar", "Sesi Lama", "Detail lama")
        context.getSharedPreferences("learning_progress", Context.MODE_PRIVATE).edit()
            .putBoolean("completed_0", true)
            .commit()
        context.getSharedPreferences("gpl_word_quest_progress_v1", Context.MODE_PRIVATE).edit()
            .putBoolean("w1_l1_completed", true)
            .putInt("w1_l1_stars", 3)
            .putInt("w1_l1_score", 700)
            .commit()

        // Inject deterministic failure at the end of transaction before commit
        LegacyMigrationHelper.onBeforeCommitHookForTest = {
            throw IllegalStateException("Simulated mid-migration crash")
        }

        var failed = false
        try {
            LegacyMigrationHelper.migrateIfNeeded(context, db)
        } catch (_: IllegalStateException) {
            failed = true
        }
        assertTrue(failed)

        // All Room tables must remain empty / unmigrated AND welcome coins must NOT be granted to legacy prefs
        assertNull(db.settingsDao().getSettings())
        assertNull(db.profileDao().getProfile())
        assertEquals(0, db.lessonProgressDao().observeAll().first().size)
        assertEquals(0, db.wordQuestDao().observeAllLevels().first().size)
        assertEquals(0, db.historyDao().count())
        assertEquals(0, db.coinTransactionDao().count())
        val coinPrefsAfterAbort = context.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE)
        assertTrue(!coinPrefsAfterAbort.contains("balance"))
        assertEquals(0, coinPrefsAfterAbort.getInt("balance", 0))

        // Clear failure hook and retry -> clean migration with zero duplicates
        LegacyMigrationHelper.onBeforeCommitHookForTest = null
        LegacyMigrationHelper.migrateIfNeeded(context, db)

        val settings = db.settingsDao().getSettings()
        assertNotNull(settings)
        assertTrue(settings!!.legacyMigrated)

        val profile = db.profileDao().getProfile()
        assertNotNull(profile)
        assertEquals("Pertaki Pakpak", profile!!.displayName)
        assertEquals(100, profile.coins)
        assertEquals(100, GPLCoinManager.getBalance(context))
        assertEquals(1, db.historyDao().count())
        assertEquals(1, db.coinTransactionDao().count())
        assertTrue(db.wordQuestDao().getLevel("w1_l1")?.completed == true)

        // Running migrateIfNeeded again is an idempotent no-op
        LegacyMigrationHelper.migrateIfNeeded(context, db)
        assertEquals(1, db.historyDao().count())
        assertEquals(1, db.coinTransactionDao().count())
    }

    @Test
    fun repositoryGameResultTransactionsRollBackOnExceptionAndDeduplicateSessionKey() = runBlocking {
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        repo.resetGameProgress("cocokkan_kata")

        val photoId = "photo_tx_${System.nanoTime()}"
        repo.saveCustomPuzzlePhoto(
            CustomPuzzlePhotoEntity(
                photoId = photoId,
                title = "Uji Transaksi",
                imagePath = "/tmp/$photoId.jpg",
                thumbPath = "/tmp/${photoId}_thumb.jpg",
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 3,
                defaultRows = 3
            )
        )

        val profileBefore = repo.profileFlow.first()
        val coinsBeforePrefs = GPLCoinManager.getBalance(context)
        val summaryBefore = repo.gameSummariesFlow.first()["cocokkan_kata"]
        val playedBefore = summaryBefore?.gamesPlayed ?: 0
        val wqBefore = repo.wordQuestLevelsFlow.first()["w1_l2"]
        val sessionsBefore = repo.customPuzzleSessionsFlow.first().count { it.photoId == photoId }

        // Force rollback before transaction commit
        repo.onBeforeRecordCommitHookForTest = {
            throw IllegalStateException("Simulated SQLite write error")
        }

        val bonusFailed = runCatching {
            repo.recordBonusGameResult(
                gameId = "cocokkan_kata",
                level = 1,
                maxLevel = 10,
                score = 999,
                stars = 3,
                correctCount = 6,
                mistakes = 0,
                passed = true,
                historyType = "Game",
                historyTitle = "Rollback Check",
                detail = "Should rollback",
                sessionKey = "tx_rollback_bonus"
            )
        }.isFailure
        val wqFailed = runCatching {
            repo.recordWordQuestResult(
                world = QuestWorld.entries.first(),
                level = 2,
                stars = 3,
                score = 888,
                correctCount = 5,
                mistakes = 0,
                passed = true,
                sessionKey = "tx_rollback_wq"
            )
        }.isFailure
        val customFailed = runCatching {
            repo.recordCustomPuzzleSession(
                photoId = photoId,
                photoTitle = "Uji Transaksi",
                mode = "SLIDING",
                cols = 3,
                rows = 3,
                status = "COMPLETED",
                moves = 10,
                elapsedSeconds = 8,
                mistakes = 0,
                sessionKey = "tx_rollback_cp"
            )
        }.isFailure

        assertTrue(bonusFailed && wqFailed && customFailed)
        assertEquals(profileBefore.xp, repo.profileFlow.first().xp)
        assertEquals(profileBefore.coins, repo.profileFlow.first().coins)
        assertEquals(coinsBeforePrefs, GPLCoinManager.getBalance(context))
        assertEquals(playedBefore, repo.gameSummariesFlow.first()["cocokkan_kata"]?.gamesPlayed ?: 0)
        assertEquals(wqBefore, repo.wordQuestLevelsFlow.first()["w1_l2"])
        assertEquals(sessionsBefore, repo.customPuzzleSessionsFlow.first().count { it.photoId == photoId })

        // Clear hook -> first call succeeds, duplicate sessionKey call is safely ignored
        repo.onBeforeRecordCommitHookForTest = null
        val dupKey = "bonus_dedup_${System.nanoTime()}"
        repo.recordBonusGameResult(
            gameId = "cocokkan_kata",
            level = 2,
            maxLevel = 10,
            score = 650,
            stars = 3,
            correctCount = 6,
            mistakes = 0,
            passed = true,
            historyType = "Game",
            historyTitle = "Dedup Pass",
            detail = "Skor 650",
            sessionKey = dupKey
        )
        val afterFirstXp = repo.profileFlow.first().xp
        val afterFirstCoins = repo.profileFlow.first().coins
        val afterFirstPlayed = repo.gameSummariesFlow.first()["cocokkan_kata"]?.gamesPlayed ?: 0
        assertEquals(playedBefore + 1, afterFirstPlayed)

        // Replay exact same sessionKey -> zero double increment
        repo.recordBonusGameResult(
            gameId = "cocokkan_kata",
            level = 2,
            maxLevel = 10,
            score = 650,
            stars = 3,
            correctCount = 6,
            mistakes = 0,
            passed = true,
            historyType = "Game",
            historyTitle = "Dedup Pass",
            detail = "Skor 650",
            sessionKey = dupKey
        )
        assertEquals(afterFirstXp, repo.profileFlow.first().xp)
        assertEquals(afterFirstCoins, repo.profileFlow.first().coins)
        assertEquals(afterFirstPlayed, repo.gameSummariesFlow.first()["cocokkan_kata"]?.gamesPlayed ?: 0)

        repo.deleteCustomPuzzlePhoto(photoId)
    }

    @Test
    fun puzzleBitmapSlicerLoadDrawableStageImageDownsamplesAndCaches() = runBlocking {
        PuzzleThumbnailCache.clear()
        val first = PuzzleBitmapSlicer.loadDrawableStageImage(
            resources = context.resources,
            imageRes = R.drawable.img_budaya_sopo_mbelin,
            maxTargetPx = 800
        )
        assertNotNull(first)
        assertTrue(first!!.width > 0 && first.height > 0)
        assertTrue(maxOf(first.width, first.height) <= 900)

        val second = PuzzleBitmapSlicer.loadDrawableStageImage(
            resources = context.resources,
            imageRes = R.drawable.img_budaya_sopo_mbelin,
            maxTargetPx = 800
        )
        assertSame(first, second)
    }
}
