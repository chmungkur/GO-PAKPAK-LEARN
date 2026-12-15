package com.gopakpak.learn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.CompletedContentEntity
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.LegacyMigrationHelper
import com.gopakpak.learn.puzzle.CustomPuzzleStorage
import com.gopakpak.learn.puzzle.PuzzleShareHelper
import com.gopakpak.learn.puzzle.PuzzleShareSummary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GplDatabaseMigrationAndRepositoryTest {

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
        db.close()
    }

    @Test
    fun legacySharedPreferencesMigrateNonDestructivelyIntoRoom() = runBlocking {
        // Seed legacy prefs matching prior GPL versions
        context.getSharedPreferences("gpl_features_v1", Context.MODE_PRIVATE).edit()
            .putString("profile_name", "Beru Pakpak")
            .putString("profile_avatar", "🦁")
            .commit()
        context.getSharedPreferences("gpl_settings", Context.MODE_PRIVATE).edit()
            .putBoolean("sound", false)
            .putInt("font_size", 2)
            .putBoolean("notifications", true)
            .commit()
        context.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE).edit()
            .putInt("balance", 275)
            .commit()
        context.getSharedPreferences("learning_progress", Context.MODE_PRIVATE).edit()
            .putBoolean("completed_0", true)
            .commit()
        context.getSharedPreferences("gpl_word_quest_progress_v1", Context.MODE_PRIVATE).edit()
            .putBoolean("w1_l1_completed", true)
            .putInt("w1_l1_stars", 3)
            .putInt("w1_l1_score", 620)
            .commit()

        LegacyMigrationHelper.migrateIfNeeded(context, db)

        val profile = db.profileDao().getProfile()
        assertNotNull(profile)
        assertEquals("Beru Pakpak", profile!!.displayName)
        assertEquals("🦁", profile.avatarEmoji)
        assertEquals(275, profile.coins)

        val settings = db.settingsDao().getSettings()
        assertNotNull(settings)
        assertFalse(settings!!.soundEnabled)
        assertEquals(2, settings.fontScalePreset)
        assertTrue(settings.remindersEnabled)
        assertTrue(settings.legacyMigrated)

        val lesson0 = db.lessonProgressDao().getById("kosakata")
        assertTrue(lesson0?.completed == true)

        val wqLevel = db.wordQuestDao().getLevel("w1_l1")
        assertTrue(wqLevel?.completed == true)
        assertEquals(3, wqLevel?.bestStars)
        assertEquals(620, wqLevel?.bestScore)

        // Verify legacy preferences were preserved (non-destructive)
        assertEquals(
            275,
            context.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE)
                .getInt("balance", 0)
        )
    }

    @Test
    fun repositoryXpLevelCoinAndAchievementHelpersWorkCorrectly() = runBlocking {
        assertEquals(1, GplRepository.levelFromXp(0))
        assertEquals(2, GplRepository.levelFromXp(200))
        assertEquals("Tunas Bahasa", GplRepository.titleForLevel(1))
        assertEquals("Empu Budaya Pakpak", GplRepository.titleForLevel(12))

        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        val beforeBalance = repo.earnCoins(50, "Uji Test Koin")
        assertTrue(beforeBalance >= 50)
        assertTrue(repo.spendCoins(20, "Uji Belanja Koin"))
        assertFalse(repo.spendCoins(999_999, "Harus Gagal"))
    }

    @Test
    fun legacyUmpamaFavoriteKeysMigrateToNormalizedPrefix() = runBlocking {
        context.getSharedPreferences("gpl_features_v1", Context.MODE_PRIVATE).edit()
            .putStringSet("favorites", setOf("u:1", "umpama:2"))
            .commit()

        LegacyMigrationHelper.migrateIfNeeded(context, db)

        val favKeys = db.favoriteDao().observeAll().first().map { it.key }.toSet()
        assertTrue("umpama:1" in favKeys)
        assertTrue("umpama:2" in favKeys)
        assertFalse("u:1" in favKeys)
    }

    @Test
    fun migration1To2PreservesCompletedLessonsAndNormalizesFavorites() = runBlocking {
        val dbName = "migration_1_2_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learner_profile` (`id` INTEGER NOT NULL, `displayName` TEXT NOT NULL, `avatarEmoji` TEXT NOT NULL, `xp` INTEGER NOT NULL, `coins` INTEGER NOT NULL, `streakDays` INTEGER NOT NULL, `lastActiveEpochDay` INTEGER NOT NULL, `totalCorrectAnswers` INTEGER NOT NULL, `totalSessions` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `user_settings` (`id` INTEGER NOT NULL, `darkMode` INTEGER NOT NULL, `soundEnabled` INTEGER NOT NULL, `bgmEnabled` INTEGER NOT NULL, `sfxVolume` REAL NOT NULL, `bgmVolume` REAL NOT NULL, `fontScalePreset` INTEGER NOT NULL, `dailyGoalXp` INTEGER NOT NULL, `remindersEnabled` INTEGER NOT NULL, `legacyMigrated` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `lesson_progress` (`lessonId` TEXT NOT NULL, `completed` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `favorites` (`key` TEXT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`key`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learning_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `detail` TEXT NOT NULL, `xpEarned` INTEGER NOT NULL, `coinsEarned` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `coin_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` INTEGER NOT NULL, `type` TEXT NOT NULL, `description` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `word_quest_levels` (`levelKey` TEXT NOT NULL, `worldId` INTEGER NOT NULL, `level` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `bestStars` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`levelKey`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `game_summaries` (`gameId` TEXT NOT NULL, `gamesPlayed` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, `unlockedLevel` INTEGER NOT NULL, `totalCorrect` INTEGER NOT NULL, `totalMistakes` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`gameId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `icon` TEXT NOT NULL, `unlocked` INTEGER NOT NULL, `unlockedAt` INTEGER, `progress` INTEGER NOT NULL, `target` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learned_words` (`normalizedWord` TEXT NOT NULL, `pakpak` TEXT NOT NULL, `indonesia` TEXT NOT NULL, `learnedAt` INTEGER NOT NULL, PRIMARY KEY(`normalizedWord`))"
                        )

                        sqLiteDb.execSQL(
                            "INSERT INTO lesson_progress (`lessonId`, `completed`, `progressPercent`, `updatedAt`) VALUES ('kosakata', 1, 100, 1000)"
                        )
                        sqLiteDb.execSQL(
                            "INSERT INTO lesson_progress (`lessonId`, `completed`, `progressPercent`, `updatedAt`) VALUES ('salam', 0, 0, 1000)"
                        )
                        sqLiteDb.execSQL(
                            "INSERT INTO favorites (`key`, `type`, `title`, `subtitle`, `createdAt`) VALUES ('u:7', 'Umpama', 'Judul', 'Arti', 1000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v1Helper.writableDatabase
        v1Helper.close()

        val migratedDb = Room.databaseBuilder(context, GplDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(GplDatabase.MIGRATION_1_2, GplDatabase.MIGRATION_2_3, GplDatabase.MIGRATION_3_4)
            .build()
        try {
            val kosakata = migratedDb.lessonProgressDao().getById("kosakata")
            val salam = migratedDb.lessonProgressDao().getById("salam")
            assertTrue(kosakata?.completed == true && kosakata.rewardClaimed)
            assertFalse(salam?.rewardClaimed ?: true)

            val favKeys = migratedDb.favoriteDao().observeAll().first().map { it.key }
            assertTrue("umpama:7" in favKeys)
            assertFalse("u:7" in favKeys)

            migratedDb.completedContentDao().insertIgnore(
                CompletedContentEntity(contentKey = "umpama:7", type = "Umpama")
            )
            assertTrue(migratedDb.completedContentDao().exists("umpama:7"))
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun lessonAndContentRewardsAreAwardedOnlyOnceAndGameProgressionRequiresPassing() = runBlocking {
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()

        val uniqueLessonId = "lesson_once_${System.nanoTime()}"
        val beforeLesson = repo.profileFlow.first()
        repo.toggleLessonCompleted(uniqueLessonId, "Materi Uji")
        val afterFirstComplete = repo.profileFlow.first()
        assertEquals(beforeLesson.xp + 45, afterFirstComplete.xp)
        assertEquals(beforeLesson.coins + 10, afterFirstComplete.coins)

        // Untoggle and re-toggle must NOT award XP/coins again
        repo.toggleLessonCompleted(uniqueLessonId, "Materi Uji")
        repo.toggleLessonCompleted(uniqueLessonId, "Materi Uji")
        val afterReToggle = repo.profileFlow.first()
        assertEquals(afterFirstComplete.xp, afterReToggle.xp)
        assertEquals(afterFirstComplete.coins, afterReToggle.coins)

        // Content completion once (Umpama/Dialog) awards only on first claim
        val contentKey = "umpama:test_${System.nanoTime()}"
        assertTrue(repo.markContentCompletedOnce(contentKey, "Umpama", "Tes", "Arti", xp = 10, coins = 2))
        val afterFirstContent = repo.profileFlow.first()
        assertEquals(afterReToggle.xp + 10, afterFirstContent.xp)
        assertEquals(afterReToggle.coins + 2, afterFirstContent.coins)

        assertFalse(repo.markContentCompletedOnce(contentKey, "Umpama", "Tes", "Arti", xp = 10, coins = 2))
        val afterSecondContent = repo.profileFlow.first()
        assertEquals(afterFirstContent.xp, afterSecondContent.xp)
        assertEquals(afterFirstContent.coins, afterSecondContent.coins)

        // Game mastery gating: failed attempt must NOT unlock next level; puzzle_gambar unlocks up to 10
        repo.resetGameProgress("puzzle_gambar")
        repo.recordBonusGameResult(
            gameId = "puzzle_gambar",
            level = 5,
            maxLevel = 10,
            score = 100,
            stars = 0,
            correctCount = 2,
            mistakes = 5,
            passed = false,
            historyType = "Game Budaya",
            historyTitle = "Puzzle Fail",
            detail = "Latihan"
        )
        assertEquals(1, repo.gameSummariesFlow.first()["puzzle_gambar"]?.unlockedLevel)

        repo.recordBonusGameResult(
            gameId = "puzzle_gambar",
            level = 5,
            maxLevel = 10,
            score = 450,
            stars = 3,
            correctCount = 9,
            mistakes = 2,
            passed = true,
            historyType = "Game Budaya",
            historyTitle = "Puzzle Pass Lv5",
            detail = "Skor 450"
        )
        assertEquals(6, repo.gameSummariesFlow.first()["puzzle_gambar"]?.unlockedLevel)
        assertTrue(GplRepository.bonusGameLevelKey("puzzle_gambar", 5) in repo.completedContentKeysFlow.first())

        repo.recordBonusGameResult(
            gameId = "puzzle_gambar",
            level = 10,
            maxLevel = 10,
            score = 680,
            stars = 3,
            correctCount = 9,
            mistakes = 0,
            passed = true,
            historyType = "Game Budaya",
            historyTitle = "Puzzle Gambar Tahap 10",
            detail = "Skor 680 • 3 bintang"
        )
        assertEquals(10, repo.gameSummariesFlow.first()["puzzle_gambar"]?.unlockedLevel)
        assertTrue(GplRepository.bonusGameLevelKey("puzzle_gambar", 10) in repo.completedContentKeysFlow.first())

        repo.resetGameProgress("puzzle_gambar")
        assertEquals(1, repo.gameSummariesFlow.first()["puzzle_gambar"]?.unlockedLevel)
        assertFalse(GplRepository.bonusGameLevelKey("puzzle_gambar", 10) in repo.completedContentKeysFlow.first())

        // Failed Cocokkan Kata attempt keeps unlockedLevel unchanged
        repo.resetGameProgress("cocokkan_kata")
        repo.recordCocokkanKataResult(level = 1, score = 50, stars = 0, matchedPairs = 4, mistakes = 6, passed = false)
        assertEquals(1, repo.gameSummariesFlow.first()["cocokkan_kata"]?.unlockedLevel)
        repo.recordCocokkanKataResult(level = 4, score = 800, stars = 3, matchedPairs = 8, mistakes = 0, passed = true)
        assertEquals(5, repo.gameSummariesFlow.first()["cocokkan_kata"]?.unlockedLevel)
    }

    @Test
    fun migration2To3PreservesExistingPuzzleGambarAndCreatesCustomTables() = runBlocking {
        val dbName = "migration_2_3_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val v2Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learner_profile` (`id` INTEGER NOT NULL, `displayName` TEXT NOT NULL, `avatarEmoji` TEXT NOT NULL, `xp` INTEGER NOT NULL, `coins` INTEGER NOT NULL, `streakDays` INTEGER NOT NULL, `lastActiveEpochDay` INTEGER NOT NULL, `totalCorrectAnswers` INTEGER NOT NULL, `totalSessions` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `user_settings` (`id` INTEGER NOT NULL, `darkMode` INTEGER NOT NULL, `soundEnabled` INTEGER NOT NULL, `bgmEnabled` INTEGER NOT NULL, `sfxVolume` REAL NOT NULL, `bgmVolume` REAL NOT NULL, `fontScalePreset` INTEGER NOT NULL, `dailyGoalXp` INTEGER NOT NULL, `remindersEnabled` INTEGER NOT NULL, `legacyMigrated` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `lesson_progress` (`lessonId` TEXT NOT NULL, `completed` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `rewardClaimed` INTEGER NOT NULL DEFAULT 0, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `favorites` (`key` TEXT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`key`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learning_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `detail` TEXT NOT NULL, `xpEarned` INTEGER NOT NULL, `coinsEarned` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `coin_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` INTEGER NOT NULL, `type` TEXT NOT NULL, `description` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `word_quest_levels` (`levelKey` TEXT NOT NULL, `worldId` INTEGER NOT NULL, `level` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `bestStars` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`levelKey`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `game_summaries` (`gameId` TEXT NOT NULL, `gamesPlayed` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, `unlockedLevel` INTEGER NOT NULL, `totalCorrect` INTEGER NOT NULL, `totalMistakes` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`gameId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `icon` TEXT NOT NULL, `unlocked` INTEGER NOT NULL, `unlockedAt` INTEGER, `progress` INTEGER NOT NULL, `target` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learned_words` (`normalizedWord` TEXT NOT NULL, `pakpak` TEXT NOT NULL, `indonesia` TEXT NOT NULL, `learnedAt` INTEGER NOT NULL, PRIMARY KEY(`normalizedWord`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `completed_content` (`contentKey` TEXT NOT NULL, `type` TEXT NOT NULL, `completedAt` INTEGER NOT NULL, PRIMARY KEY(`contentKey`))"
                        )
                        sqLiteDb.execSQL(
                            "INSERT INTO game_summaries (`gameId`, `gamesPlayed`, `bestScore`, `unlockedLevel`, `totalCorrect`, `totalMistakes`, `updatedAt`) VALUES ('puzzle_gambar', 6, 640, 7, 54, 12, 5000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v2Helper.writableDatabase
        v2Helper.close()

        val migratedDb = Room.databaseBuilder(context, GplDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(GplDatabase.MIGRATION_2_3, GplDatabase.MIGRATION_3_4)
            .build()
        try {
            val summary = migratedDb.gameSummaryDao().getById("puzzle_gambar")
            assertNotNull(summary)
            assertEquals(7, summary!!.unlockedLevel)
            assertEquals(640, summary.bestScore)

            val photo = CustomPuzzlePhotoEntity(
                photoId = "photo_mig_1",
                title = "Danau Toba",
                imagePath = "/tmp/img.jpg",
                thumbPath = "/tmp/thumb.jpg",
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 3,
                defaultRows = 3
            )
            migratedDb.customPuzzleDao().upsertPhoto(photo)
            assertEquals("Danau Toba", migratedDb.customPuzzleDao().getPhoto("photo_mig_1")?.title)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun customPuzzleRecordsTrackBestTimeAndMovesSeparatelyAndIgnoreAbandonedSessions() = runBlocking {
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()
        val photoId = "photo_rec_${System.nanoTime()}"
        repo.saveCustomPuzzlePhoto(
            CustomPuzzlePhotoEntity(
                photoId = photoId,
                title = "Foto Rekor",
                imagePath = "/tmp/$photoId.jpg",
                thumbPath = "/tmp/${photoId}_thumb.jpg",
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 4,
                defaultRows = 4
            )
        )

        // Completion 1: 40s, 65 moves -> both new records
        val (newT1, newM1) = repo.recordCustomPuzzleSession(
            photoId = photoId,
            photoTitle = "Foto Rekor",
            mode = "SLIDING",
            cols = 4,
            rows = 4,
            status = "COMPLETED",
            moves = 65,
            elapsedSeconds = 40,
            mistakes = 0
        )
        assertTrue(newT1)
        assertTrue(newM1)

        // Completion 2: slower time (55s), fewer moves (50) -> ONLY bestMoves improves
        val (newT2, newM2) = repo.recordCustomPuzzleSession(
            photoId = photoId,
            photoTitle = "Foto Rekor",
            mode = "SLIDING",
            cols = 4,
            rows = 4,
            status = "COMPLETED",
            moves = 50,
            elapsedSeconds = 55,
            mistakes = 0
        )
        assertFalse(newT2)
        assertTrue(newM2)

        // Abandoned & Restarted sessions: faster/fewer moves MUST NOT overwrite best records
        val (newT3, newM3) = repo.recordCustomPuzzleSession(
            photoId = photoId,
            photoTitle = "Foto Rekor",
            mode = "SLIDING",
            cols = 4,
            rows = 4,
            status = "ABANDONED",
            moves = 5,
            elapsedSeconds = 3,
            mistakes = 0
        )
        assertFalse(newT3)
        assertFalse(newM3)

        repo.recordCustomPuzzleSession(
            photoId = photoId,
            photoTitle = "Foto Rekor",
            mode = "SLIDING",
            cols = 4,
            rows = 4,
            status = "RESTARTED",
            moves = 8,
            elapsedSeconds = 4,
            mistakes = 0
        )

        // Different mode (JIGSAW) tracks its own separate record
        repo.recordCustomPuzzleSession(
            photoId = photoId,
            photoTitle = "Foto Rekor",
            mode = "JIGSAW",
            cols = 4,
            rows = 4,
            status = "COMPLETED",
            moves = 16,
            elapsedSeconds = 22,
            mistakes = 0
        )

        val records = repo.customPuzzleRecordsFlow.first().filter { it.photoId == photoId }
        val slidingRec = records.first { it.mode == "SLIDING" && it.cols == 4 && it.rows == 4 }
        val jigsawRec = records.first { it.mode == "JIGSAW" && it.cols == 4 && it.rows == 4 }

        assertEquals(40, slidingRec.bestTimeSeconds)
        assertEquals(50, slidingRec.bestMoves)
        assertEquals(4, slidingRec.attempts)
        assertEquals(2, slidingRec.completions)

        assertEquals(22, jigsawRec.bestTimeSeconds)
        assertEquals(16, jigsawRec.bestMoves)
        assertEquals(1, jigsawRec.completions)

        repo.deleteCustomPuzzlePhoto(photoId)
    }

    @Test
    fun deleteCustomPuzzlePhotoIsolatesSinglePhotoAndPreservesOthersAndPuzzleGambar() = runBlocking {
        val repo = GplRepository.getInstance(context)
        repo.ensureInitialized()

        // Ensure built-in puzzle_gambar has progress
        repo.recordBonusGameResult(
            gameId = "puzzle_gambar",
            level = 2,
            maxLevel = 10,
            score = 520,
            stars = 3,
            correctCount = 9,
            mistakes = 1,
            passed = true,
            historyType = "Game Budaya",
            historyTitle = "Puzzle Stage 2",
            detail = "Skor 520"
        )
        val builtInUnlockedBefore = repo.gameSummariesFlow.first()["puzzle_gambar"]?.unlockedLevel ?: 1

        val srcA = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        val srcB = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val savedA = CustomPuzzleStorage.saveCroppedPhoto(context, srcA, zoom = 1f, panXFraction = 0f, panYFraction = 0f)!!
        val savedB = CustomPuzzleStorage.saveCroppedPhoto(context, srcB, zoom = 1f, panXFraction = 0f, panYFraction = 0f)!!
        assertNotEquals(savedA.photoId, savedB.photoId)

        repo.saveCustomPuzzlePhoto(
            CustomPuzzlePhotoEntity(
                photoId = savedA.photoId,
                title = "Foto A",
                imagePath = savedA.imagePath,
                thumbPath = savedA.thumbPath,
                sourceType = "GALLERY",
                defaultMode = "SLIDING",
                defaultCols = 3,
                defaultRows = 3
            )
        )
        repo.saveCustomPuzzlePhoto(
            CustomPuzzlePhotoEntity(
                photoId = savedB.photoId,
                title = "Foto B",
                imagePath = savedB.imagePath,
                thumbPath = savedB.thumbPath,
                sourceType = "CAMERA",
                defaultMode = "JIGSAW",
                defaultCols = 3,
                defaultRows = 3
            )
        )
        repo.recordCustomPuzzleSession(savedA.photoId, "Foto A", "SLIDING", 3, 3, "COMPLETED", 20, 15, 0)
        repo.recordCustomPuzzleSession(savedB.photoId, "Foto B", "JIGSAW", 3, 3, "COMPLETED", 9, 12, 0)

        assertTrue(File(savedA.imagePath).exists())
        assertTrue(File(savedA.thumbPath).exists())
        assertTrue(File(savedB.imagePath).exists())
        assertTrue(File(savedB.thumbPath).exists())

        // Delete ONLY Foto A
        repo.deleteCustomPuzzlePhoto(savedA.photoId)

        assertFalse(File(savedA.imagePath).exists())
        assertFalse(File(savedA.thumbPath).exists())
        assertTrue(File(savedB.imagePath).exists())
        assertTrue(File(savedB.thumbPath).exists())

        val remainingPhotos = repo.customPuzzlePhotosFlow.first()
        assertFalse(remainingPhotos.any { it.photoId == savedA.photoId })
        assertTrue(remainingPhotos.any { it.photoId == savedB.photoId })
        assertTrue(repo.customPuzzleRecordsFlow.first().none { it.photoId == savedA.photoId })
        assertTrue(repo.customPuzzleRecordsFlow.first().any { it.photoId == savedB.photoId })
        assertTrue(repo.customPuzzleSessionsFlow.first().none { it.photoId == savedA.photoId })
        assertTrue(repo.customPuzzleSessionsFlow.first().any { it.photoId == savedB.photoId })

        // Built-in Puzzle Gambar progress remains untouched
        assertEquals(builtInUnlockedBefore, repo.gameSummariesFlow.first()["puzzle_gambar"]?.unlockedLevel)

        // Cleanup remaining test photo
        repo.deleteCustomPuzzlePhoto(savedB.photoId)
        assertFalse(File(savedB.imagePath).exists())
    }

    @Test
    fun customPuzzleStorageCropExifAndShareCardWorkOffline() {
        val rect = CustomPuzzleStorage.computeSquareCropRect(
            srcWidth = 1200,
            srcHeight = 800,
            zoom = 2f,
            panXFraction = 0.5f,
            panYFraction = -0.5f
        )
        assertEquals(400, rect.width())
        assertEquals(400, rect.height())
        assertTrue(rect.left >= 0 && rect.right <= 1200)
        assertTrue(rect.top >= 0 && rect.bottom <= 800)

        val wideBmp = Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888)
        val rotated = CustomPuzzleStorage.applyExifOrientation(wideBmp, ExifInterface.ORIENTATION_ROTATE_90)
        assertEquals(400, rotated.width)
        assertEquals(800, rotated.height)

        val cropped = CustomPuzzleStorage.cropSquareBitmap(rotated, zoom = 1.5f, panXFraction = 0f, panYFraction = 0f, outputSizePx = 512)
        assertEquals(512, cropped.width)
        assertEquals(512, cropped.height)
        assertEquals("45d", CustomPuzzleStorage.formatDuration(45))
        assertEquals("2m 05d", CustomPuzzleStorage.formatDuration(125))

        val shareBmp = PuzzleShareHelper.renderShareCardBitmap(
            PuzzleShareSummary(
                photoTitle = "Keluarga di Sopo Mbelin",
                imagePath = "/nonexistent/fallback_still_renders.jpg",
                modeLabel = "Sliding Puzzle",
                gridLabel = "4×4",
                elapsedSeconds = 65,
                moves = 38,
                stars = 3,
                isNewBestTime = true,
                isNewBestMoves = true
            )
        )
        assertEquals(1080, shareBmp.width)
        assertEquals(1320, shareBmp.height)
        shareBmp.recycle()
        cropped.recycle()
        rotated.recycle()
    }
}
