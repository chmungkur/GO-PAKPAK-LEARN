package com.gopakpak.learn.data.local

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gopakpak.learn.GPLCoinManager
import com.gopakpak.learn.GPLStore
import com.gopakpak.learn.PakpakAnimalVocabulary
import com.gopakpak.learn.PakpakVocabulary
import com.gopakpak.learn.PakpakWordQuestProgress
import com.gopakpak.learn.QuestWorld
import com.gopakpak.learn.UmpamaRepository
import java.util.concurrent.TimeUnit

@Database(
    entities = [
        LearnerProfileEntity::class,
        UserSettingsEntity::class,
        LessonProgressEntity::class,
        FavoriteEntity::class,
        HistoryEntity::class,
        CoinTransactionEntity::class,
        WordQuestLevelEntity::class,
        GameSummaryEntity::class,
        AchievementEntity::class,
        LearnedWordEntity::class,
        CompletedContentEntity::class,
        CustomPuzzlePhotoEntity::class,
        CustomPuzzleRecordEntity::class,
        CustomPuzzleSessionEntity::class,
        EncyclopediaBookmarkEntity::class,
        EncyclopediaFavoriteEntity::class,
        EncyclopediaReadingProgressEntity::class,
        EncyclopediaHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GplDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun settingsDao(): SettingsDao
    abstract fun lessonProgressDao(): LessonProgressDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun historyDao(): HistoryDao
    abstract fun coinTransactionDao(): CoinTransactionDao
    abstract fun wordQuestDao(): WordQuestDao
    abstract fun gameSummaryDao(): GameSummaryDao
    abstract fun achievementDao(): AchievementDao
    abstract fun learnedWordDao(): LearnedWordDao
    abstract fun completedContentDao(): CompletedContentDao
    abstract fun customPuzzleDao(): CustomPuzzleDao
    abstract fun encyclopediaDao(): EncyclopediaDao

    companion object {
        @Volatile
        private var INSTANCE: GplDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE lesson_progress ADD COLUMN rewardClaimed INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE lesson_progress SET rewardClaimed = 1 WHERE completed = 1"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `completed_content` (`contentKey` TEXT NOT NULL, `type` TEXT NOT NULL, `completedAt` INTEGER NOT NULL, PRIMARY KEY(`contentKey`))"
                )
                db.execSQL(
                    "UPDATE favorites SET `key` = 'umpama:' || substr(`key`, 3) WHERE `key` LIKE 'u:%' AND NOT EXISTS (SELECT 1 FROM favorites f2 WHERE f2.`key` = 'umpama:' || substr(favorites.`key`, 3))"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_puzzle_photos` (`photoId` TEXT NOT NULL, `title` TEXT NOT NULL, `imagePath` TEXT NOT NULL, `thumbPath` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `defaultMode` TEXT NOT NULL, `defaultCols` INTEGER NOT NULL, `defaultRows` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `lastPlayedAt` INTEGER, PRIMARY KEY(`photoId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_puzzle_records` (`recordKey` TEXT NOT NULL, `photoId` TEXT NOT NULL, `mode` TEXT NOT NULL, `cols` INTEGER NOT NULL, `rows` INTEGER NOT NULL, `bestTimeSeconds` INTEGER, `bestTimeAchievedAt` INTEGER, `bestMoves` INTEGER, `bestMovesAchievedAt` INTEGER, `attempts` INTEGER NOT NULL, `completions` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`recordKey`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_puzzle_sessions` (`sessionId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `photoId` TEXT NOT NULL, `photoTitle` TEXT NOT NULL, `mode` TEXT NOT NULL, `cols` INTEGER NOT NULL, `rows` INTEGER NOT NULL, `status` TEXT NOT NULL, `moves` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `mistakes` INTEGER NOT NULL, `isNewBestTime` INTEGER NOT NULL, `isNewBestMoves` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL)"
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `encyclopedia_bookmarks` (`articleId` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, `lastReadAt` INTEGER, PRIMARY KEY(`articleId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `encyclopedia_favorites` (`articleId` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `summary` TEXT NOT NULL, `favoritedAt` INTEGER NOT NULL, PRIMARY KEY(`articleId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `encyclopedia_reading_progress` (`articleId` TEXT NOT NULL, `lastSectionId` TEXT NOT NULL, `lastSectionTitle` TEXT NOT NULL, `scrollItemIndex` INTEGER NOT NULL, `scrollItemOffset` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`articleId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `encyclopedia_history` (`articleId` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `lastSectionTitle` TEXT NOT NULL, `progressPercent` INTEGER NOT NULL, `lastReadAt` INTEGER NOT NULL, PRIMARY KEY(`articleId`))"
                )
            }
        }

        fun getInstance(context: Context): GplDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GplDatabase::class.java,
                    "go_pakpak_learn_v15.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object LegacyMigrationHelper {

    fun defaultAchievementCatalog(): List<AchievementEntity> = listOf(
        AchievementEntity(
            id = "first_step",
            title = "Langkah Pertama",
            description = "Selesaikan 1 materi atau sesi latihan belajar.",
            icon = "🌱",
            target = 1
        ),
        AchievementEntity(
            id = "vocab_collector",
            title = "Kolektor Kosakata",
            description = "Pelajari 25 kata dalam bahasa Pakpak.",
            icon = "📚",
            target = 25
        ),
        AchievementEntity(
            id = "vocab_master",
            title = "Penjelajah Kata",
            description = "Pelajari 100 kata dalam bahasa Pakpak.",
            icon = "🧭",
            target = 100
        ),
        AchievementEntity(
            id = "wordquest_pioneer",
            title = "Perintis Susun Kata",
            description = "Selesaikan 5 level di permainan Susun Kata.",
            icon = "🔤",
            target = 5
        ),
        AchievementEntity(
            id = "star_hunter",
            title = "Pemburu Bintang",
            description = "Kumpulkan 15 bintang di Susun Kata.",
            icon = "⭐",
            target = 15
        ),
        AchievementEntity(
            id = "matcher_pro",
            title = "Jago Cocokkan Kata",
            description = "Selesaikan 3 ronde permainan Cocokkan Kata.",
            icon = "🔗",
            target = 3
        ),
        AchievementEntity(
            id = "sentence_builder",
            title = "Perangkai Kalimat",
            description = "Selesaikan 3 ronde permainan Susun Kalimat.",
            icon = "📝",
            target = 3
        ),
        AchievementEntity(
            id = "umpama_lover",
            title = "Pecinta Kearifan",
            description = "Simpan 5 kosakata atau umpama ke Favorit.",
            icon = "💛",
            target = 5
        ),
        AchievementEntity(
            id = "streak_3",
            title = "Konsisten 3 Hari",
            description = "Belajar secara aktif selama 3 hari berturut-turut.",
            icon = "🔥",
            target = 3
        ),
        AchievementEntity(
            id = "xp_1000",
            title = "Bintang Pakpak",
            description = "Kumpulkan total 1.000 XP pembelajaran.",
            icon = "🏆",
            target = 1000
        )
    )

    @VisibleForTesting
    internal var onBeforeCommitHookForTest: (() -> Unit)? = null

    suspend fun migrateIfNeeded(context: Context, db: GplDatabase) {
        val appContext = context.applicationContext
        val existingSettings = db.settingsDao().getSettings()
        if (existingSettings?.legacyMigrated == true) {
            val catalog = defaultAchievementCatalog()
            if (db.achievementDao().getAllSync().size < catalog.size) {
                db.withTransaction {
                    ensureAchievementsSeeded(db)
                }
            }
            return
        }

        // Snapshot legacy SharedPreferences before entering the SQLite write transaction.
        val oldSettings = GPLStore.settings(appContext)
        val soundEnabled = oldSettings.getBoolean("sound", true)
        val fontPreset = oldSettings.getInt("font_size", 1).coerceIn(0, 2)
        val notifications = oldSettings.getBoolean("notifications", false)

        val coinPrefs = appContext.getSharedPreferences("gpl_global_coins_v1", Context.MODE_PRIVATE)
        val legacyCkPrefs = appContext.getSharedPreferences("gpl_cocokkan_kata_v1", Context.MODE_PRIVATE)
        val hasCoinBalance = coinPrefs.contains("balance")
        val legacyCoinBalance = if (hasCoinBalance) {
            coinPrefs.getInt("balance", 0).coerceAtLeast(0)
        } else {
            legacyCkPrefs.getInt("coins", 0).coerceAtLeast(0)
        }
        val initialCoins = if (legacyCoinBalance > 0 || hasCoinBalance) {
            legacyCoinBalance
        } else {
            100 // Starter welcome coins for brand-new learners
        }
        val shouldGrantWelcomeCoins = !hasCoinBalance && initialCoins > legacyCoinBalance

        val todayEpochDay = GplRepository.localEpochDay()
        val quizPrefs = appContext.getSharedPreferences("quiz_results", Context.MODE_PRIVATE)
        val legacyQuizSessions = quizPrefs.getInt("quiz_count", 0).coerceAtLeast(0)
        val legacyQuizBest = quizPrefs.getInt("best_score", 0).coerceAtLeast(0)

        val lessonPrefs = appContext.getSharedPreferences("learning_progress", Context.MODE_PRIVATE)
        val lessonKeyPairs = listOf(
            "kosakata" to "completed_0",
            "salam" to "completed_1",
            "hewan" to "completed_animals",
            "angka" to "completed_2",
            "keluarga" to "completed_3",
            "tatabahasa" to "completed_4",
            "kalimat" to "completed_5"
        )
        val lessonEntities = lessonKeyPairs.map { (lessonId, oldKey) ->
            val done = lessonPrefs.getBoolean(oldKey, false)
            LessonProgressEntity(
                lessonId = lessonId,
                completed = done,
                progressPercent = if (done) 100 else 0,
                rewardClaimed = done
            )
        }

        val wqLevels = mutableListOf<WordQuestLevelEntity>()
        var wqCompleted = 0
        var wqBestScore = 0
        for (world in QuestWorld.entries) {
            for (level in 1..world.levelCount) {
                val p = PakpakWordQuestProgress.getLevelProgress(appContext, world, level)
                if (p.completed || p.bestScore > 0 || p.bestStars > 0) {
                    if (p.completed) wqCompleted++
                    wqBestScore = maxOf(wqBestScore, p.bestScore)
                    wqLevels.add(
                        WordQuestLevelEntity(
                            levelKey = "w${world.id}_l$level",
                            worldId = world.id,
                            level = level,
                            completed = p.completed,
                            bestStars = p.bestStars,
                            bestScore = p.bestScore
                        )
                    )
                }
            }
        }

        val ckPrefs = appContext.getSharedPreferences("gpl_cocokkan_kata_v1", Context.MODE_PRIVATE)
        val skPrefs = appContext.getSharedPreferences("gpl_susun_kalimat_v1", Context.MODE_PRIVATE)
        val ckPlayed = ckPrefs.getInt("games_played", 0).coerceAtLeast(0)
        val skPlayed = skPrefs.getInt("games_played", 0).coerceAtLeast(0)
        val gameSummaries = listOf(
            GameSummaryEntity(
                gameId = "wordquest",
                gamesPlayed = wqCompleted,
                bestScore = wqBestScore,
                unlockedLevel = (wqCompleted + 1).coerceIn(1, 50)
            ),
            GameSummaryEntity(
                gameId = "cocokkan_kata",
                gamesPlayed = ckPlayed,
                bestScore = ckPrefs.getInt("best_score", 0).coerceAtLeast(0),
                unlockedLevel = ckPrefs.getInt("unlocked_level", 1).coerceIn(1, 10)
            ),
            GameSummaryEntity(
                gameId = "susun_kalimat",
                gamesPlayed = skPlayed,
                bestScore = skPrefs.getInt("best_score", 0).coerceAtLeast(0),
                unlockedLevel = skPrefs.getInt("unlocked_level", 1).coerceIn(1, 10)
            ),
            GameSummaryEntity(
                gameId = "quiz",
                gamesPlayed = legacyQuizSessions,
                bestScore = legacyQuizBest,
                unlockedLevel = 1
            )
        )

        val featPrefs = appContext.getSharedPreferences("gpl_features_v1", Context.MODE_PRIVATE)
        val learnedSet = featPrefs.getStringSet("learned_words", emptySet()) ?: emptySet()
        val vocabMap = (PakpakVocabulary.kosakataDasar + PakpakAnimalVocabulary.data)
            .associateBy { it.pakpak.trim().lowercase() }
        val learnedEntities = learnedSet.mapNotNull { word ->
            val key = word.trim().lowercase()
            if (key.isBlank()) null
            else {
                val match = vocabMap[key]
                LearnedWordEntity(
                    normalizedWord = key,
                    pakpak = match?.pakpak ?: word,
                    indonesia = match?.indonesia ?: ""
                )
            }
        }

        val umpamaMap = try {
            UmpamaRepository.load(appContext).associateBy { "umpama:${it.id}" }
        } catch (_: Exception) {
            emptyMap()
        }
        val favEntities = GPLStore.favorites(appContext).map { favKey ->
            when {
                favKey.startsWith("u:") || favKey.startsWith("umpama:") -> {
                    val normalizedKey = if (favKey.startsWith("u:")) {
                        "umpama:${favKey.removePrefix("u:")}"
                    } else {
                        favKey
                    }
                    val item = umpamaMap[normalizedKey]
                    FavoriteEntity(
                        key = normalizedKey,
                        type = "Umpama",
                        title = item?.pakpak ?: normalizedKey.removePrefix("umpama:"),
                        subtitle = item?.artiIndonesia ?: "Umpama Pakpak"
                    )
                }
                favKey.startsWith("v:") -> {
                    val parts = favKey.removePrefix("v:").split("|")
                    FavoriteEntity(
                        key = favKey,
                        type = "Kosakata",
                        title = parts.getOrNull(0).orEmpty().ifBlank { favKey },
                        subtitle = parts.getOrNull(1).orEmpty()
                    )
                }
                else -> {
                    val parts = favKey.split("|")
                    FavoriteEntity(
                        key = favKey,
                        type = "Materi",
                        title = parts.getOrNull(0).orEmpty().ifBlank { favKey },
                        subtitle = parts.getOrNull(1).orEmpty()
                    )
                }
            }
        }

        val now = System.currentTimeMillis()
        val historyEntities = GPLStore.history(appContext).map { obj ->
            HistoryEntity(
                type = obj.optString("type", "Belajar"),
                title = obj.optString("title", "Aktivitas"),
                detail = obj.optString("detail", ""),
                timestamp = obj.optLong("time", now)
            )
        }

        val rawTxJson = coinPrefs.getString("transactions", null)
        val existingLegacyTxs = if (!rawTxJson.isNullOrBlank()) {
            try {
                val arr = org.json.JSONArray(rawTxJson)
                buildList {
                    for (i in (arr.length() - 1) downTo 0) {
                        if (size >= 50) break
                        val obj = arr.optJSONObject(i) ?: continue
                        val amt = obj.optInt("amount")
                        val t = obj.optString("type").ifBlank { if (amt >= 0) "EARN" else "SPEND" }
                        add(
                            CoinTransactionEntity(
                                amount = amt,
                                type = t,
                                description = obj.optString("description"),
                                timestamp = obj.optLong("timestamp", now)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        } else if (!hasCoinBalance && legacyCoinBalance > 0) {
            listOf(
                CoinTransactionEntity(
                    amount = legacyCoinBalance,
                    type = "MIGRATION",
                    description = "Migrasi saldo Cocokkan Kata",
                    timestamp = now
                )
            )
        } else {
            emptyList()
        }
        val txEntities = if (shouldGrantWelcomeCoins) {
            listOf(
                CoinTransactionEntity(
                    amount = initialCoins - legacyCoinBalance,
                    type = "EARN",
                    description = "Bonus Selamat Datang GPL 1.5.0",
                    timestamp = now
                )
            ) + existingLegacyTxs
        } else {
            existingLegacyTxs
        }

        val initialXp = (lessonEntities.count { it.completed } * 50) +
            (wqCompleted * 35) +
            (ckPlayed * 25) +
            (skPlayed * 25) +
            (legacyQuizSessions * 20) +
            (learnedEntities.size * 5)
        val totalSessions = lessonEntities.count { it.completed } + wqCompleted + ckPlayed + skPlayed + legacyQuizSessions
        val displayName = GPLStore.profileName(appContext)
        val avatarEmoji = GPLStore.avatar(appContext)

        var migratedNow = false
        db.withTransaction {
            val currentSettings = db.settingsDao().getSettings()
            if (currentSettings?.legacyMigrated == true) {
                ensureAchievementsSeeded(db)
                return@withTransaction
            }

            db.lessonProgressDao().upsertAll(lessonEntities)

            if (wqLevels.isNotEmpty()) {
                db.wordQuestDao().upsertAll(wqLevels)
            }

            db.gameSummaryDao().upsertAll(gameSummaries)

            if (learnedEntities.isNotEmpty()) {
                db.learnedWordDao().insertAllIgnore(learnedEntities)
            }

            if (favEntities.isNotEmpty()) {
                db.favoriteDao().insertAll(favEntities)
            }

            // HistoryEntity and CoinTransactionEntity use autogenerated PKs: guard against duplicate
            // insertion if retrying after an interrupted pre-fix partial migration.
            if (historyEntities.isNotEmpty() && db.historyDao().count() == 0) {
                db.historyDao().insertAll(historyEntities)
            }
            if (txEntities.isNotEmpty() && db.coinTransactionDao().count() == 0) {
                db.coinTransactionDao().insertAll(txEntities)
            }

            db.profileDao().upsertProfile(
                LearnerProfileEntity(
                    id = 1,
                    displayName = displayName,
                    avatarEmoji = avatarEmoji,
                    xp = initialXp,
                    coins = initialCoins,
                    streakDays = 1,
                    lastActiveEpochDay = todayEpochDay,
                    totalCorrectAnswers = 0,
                    totalSessions = totalSessions
                )
            )

            ensureAchievementsSeeded(db)

            // Mark legacyMigrated = true LAST inside the atomic transaction so any exception before
            // commit rolls back all inserted rows cleanly and remains recoverable on retry.
            db.settingsDao().upsertSettings(
                UserSettingsEntity(
                    id = 1,
                    darkMode = false,
                    soundEnabled = soundEnabled,
                    bgmEnabled = false,
                    sfxVolume = 0.85f,
                    bgmVolume = 0.35f,
                    fontScalePreset = fontPreset,
                    dailyGoalXp = 100,
                    remindersEnabled = notifications,
                    legacyMigrated = true
                )
            )

            onBeforeCommitHookForTest?.invoke()
            migratedNow = true
        }

        // Mirror starter coins to legacy SharedPreferences ONLY AFTER the Room transaction commits.
        if (migratedNow && shouldGrantWelcomeCoins) {
            val currentBalance = GPLCoinManager.getBalance(appContext)
            if (currentBalance < initialCoins) {
                GPLCoinManager.addCoins(
                    appContext,
                    initialCoins - currentBalance,
                    "Bonus Selamat Datang GPL 1.5.0"
                )
            }
        }
    }

    private suspend fun ensureAchievementsSeeded(db: GplDatabase) {
        val existing = db.achievementDao().getAllSync().associateBy { it.id }
        val merged = defaultAchievementCatalog().map { template ->
            existing[template.id] ?: template
        }
        db.achievementDao().upsertAll(merged)
    }
}
