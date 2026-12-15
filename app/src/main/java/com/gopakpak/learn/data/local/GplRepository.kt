package com.gopakpak.learn.data.local

import android.content.Context
import androidx.core.content.edit
import androidx.room.withTransaction
import com.gopakpak.learn.GPLCoinManager
import com.gopakpak.learn.GPLStore
import com.gopakpak.learn.PakpakWordQuestProgress
import com.gopakpak.learn.QuestWorld
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class GplRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val db = GplDatabase.getInstance(appContext)
    private val writeMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bonusUnlockPrefs = appContext.getSharedPreferences("gpl_unlocked_bonus_games_v1", Context.MODE_PRIVATE)
    private val onboardingPrefs = appContext.getSharedPreferences("gpl_onboarding_v1", Context.MODE_PRIVATE)
    private val _unlockedBonusGamesFlow = MutableStateFlow(
        (bonusUnlockPrefs.getStringSet("unlocked_ids", emptySet())?.toSet() ?: emptySet()) +
            ALL_BONUS_GAME_IDS
    )
    val unlockedBonusGamesFlow: StateFlow<Set<String>> = _unlockedBonusGamesFlow.asStateFlow()

    private val _onboardingDismissedFlow = MutableStateFlow(
        onboardingPrefs.getBoolean("dismissed", false)
    )
    val onboardingDismissedFlow: StateFlow<Boolean> = _onboardingDismissedFlow.asStateFlow()

    init {
        scope.launch {
            writeMutex.withLock {
                LegacyMigrationHelper.migrateIfNeeded(appContext, db)
                ensureBonusGameCompletionsBackfilledInternal()
                touchDailyStreakInternal()
                evaluateAchievementsInternal()
            }
        }
    }

    val profileFlow: Flow<LearnerProfileEntity> = db.profileDao().observeProfile()
        .map { it ?: LearnerProfileEntity() }

    val settingsFlow: Flow<UserSettingsEntity> = db.settingsDao().observeSettings()
        .map { it ?: UserSettingsEntity() }

    val lessonProgressFlow: Flow<Map<String, LessonProgressEntity>> =
        db.lessonProgressDao().observeAll()
            .map { list -> list.associateBy { it.lessonId } }

    val favoritesFlow: Flow<List<FavoriteEntity>> = db.favoriteDao().observeAll()

    val favoriteKeysFlow: Flow<Set<String>> = favoritesFlow
        .map { list -> list.map { it.key }.toSet() }

    val historyFlow: Flow<List<HistoryEntity>> = db.historyDao().observeRecent(80)

    val coinTransactionsFlow: Flow<List<CoinTransactionEntity>> =
        db.coinTransactionDao().observeRecent(100)

    val wordQuestLevelsFlow: Flow<Map<String, WordQuestLevelEntity>> =
        db.wordQuestDao().observeAllLevels()
            .map { list -> list.associateBy { it.levelKey } }

    val gameSummariesFlow: Flow<Map<String, GameSummaryEntity>> =
        db.gameSummaryDao().observeAll()
            .map { list -> list.associateBy { it.gameId } }

    val achievementsFlow: Flow<List<AchievementEntity>> = db.achievementDao().observeAll()

    val learnedCountFlow: Flow<Int> = db.learnedWordDao().observeCount()

    val learnedWordKeysFlow: Flow<Set<String>> = db.learnedWordDao().observeAll()
        .map { list -> list.map { it.normalizedWord }.toSet() }

    val completedContentKeysFlow: Flow<Set<String>> = db.completedContentDao().observeAllKeys()
        .map { it.toSet() }

    val customPuzzlePhotosFlow: Flow<List<CustomPuzzlePhotoEntity>> =
        db.customPuzzleDao().observePhotos()

    val customPuzzleRecordsFlow: Flow<List<CustomPuzzleRecordEntity>> =
        db.customPuzzleDao().observeRecords()

    val customPuzzleSessionsFlow: Flow<List<CustomPuzzleSessionEntity>> =
        db.customPuzzleDao().observeRecentSessions(80)

    suspend fun ensureInitialized() {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            ensureBonusGameCompletionsBackfilledInternal()
        }
    }

    suspend fun updateProfileIdentity(name: String, avatarEmoji: String) {
        val cleanName = name.trim().ifBlank { "Sahabat Pakpak" }.take(28)
        val cleanAvatar = avatarEmoji.ifBlank { "🌿" }
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val current = db.profileDao().getProfile() ?: LearnerProfileEntity()
            db.profileDao().upsertProfile(
                current.copy(displayName = cleanName, avatarEmoji = cleanAvatar)
            )
            GPLStore.saveProfile(appContext, cleanName, cleanAvatar)
        }
    }

    fun setOnboardingDismissed(dismissed: Boolean) {
        onboardingPrefs.edit { putBoolean("dismissed", dismissed) }
        _onboardingDismissedFlow.value = dismissed
    }

    suspend fun updateSettings(transform: (UserSettingsEntity) -> UserSettingsEntity) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val current = db.settingsDao().getSettings() ?: UserSettingsEntity()
            val updated = transform(current).copy(id = 1, legacyMigrated = true)
            db.settingsDao().upsertSettings(updated)

            GPLStore.settings(appContext).edit {
                putBoolean("sound", updated.soundEnabled)
                putInt("font_size", updated.fontScalePreset)
                putBoolean("notifications", updated.remindersEnabled)
            }
        }
    }

    suspend fun toggleLessonCompleted(lessonId: String, title: String) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val current = db.lessonProgressDao().getById(lessonId)
            val nowCompleted = !(current?.completed ?: false)
            val alreadyClaimed = current?.rewardClaimed == true
            val shouldAward = nowCompleted && !alreadyClaimed
            db.lessonProgressDao().upsert(
                LessonProgressEntity(
                    lessonId = lessonId,
                    completed = nowCompleted,
                    progressPercent = if (nowCompleted) 100 else 0,
                    rewardClaimed = alreadyClaimed || nowCompleted
                )
            )
            val legacyKey = when (lessonId) {
                "kosakata" -> "completed_0"
                "salam" -> "completed_1"
                "hewan" -> "completed_animals"
                "angka" -> "completed_2"
                "keluarga" -> "completed_3"
                "tatabahasa" -> "completed_4"
                "kalimat" -> "completed_5"
                else -> null
            }
            if (legacyKey != null) {
                appContext.getSharedPreferences("learning_progress", Context.MODE_PRIVATE)
                    .edit { putBoolean(legacyKey, nowCompleted) }
            }
            if (shouldAward) {
                awardLearningInternal(
                    xp = 45,
                    coins = 10,
                    coinReason = "Menyelesaikan Materi: $title",
                    historyType = "Materi",
                    historyTitle = title,
                    historyDetail = "Materi selesai dipelajari"
                )
            }
            evaluateAchievementsInternal()
        }
    }

    suspend fun markContentCompletedOnce(
        contentKey: String,
        type: String,
        title: String,
        detail: String,
        xp: Int,
        coins: Int
    ): Boolean {
        val normalizedKey = contentKey.trim()
        if (normalizedKey.isBlank()) return false
        return writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            if (db.completedContentDao().exists(normalizedKey)) {
                return@withLock false
            }
            db.completedContentDao().insertIgnore(
                CompletedContentEntity(contentKey = normalizedKey, type = type)
            )
            awardLearningInternal(
                xp = xp,
                coins = coins,
                coinReason = "$type: $title",
                historyType = type,
                historyTitle = title,
                historyDetail = detail
            )
            evaluateAchievementsInternal()
            true
        }
    }

    suspend fun markWordLearned(pakpak: String, indonesia: String) {
        val normalized = pakpak.trim().lowercase()
        if (normalized.isBlank()) return
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val alreadyLearned = db.learnedWordDao().exists(normalized)
            if (!alreadyLearned) {
                db.learnedWordDao().insertIgnore(
                    LearnedWordEntity(
                        normalizedWord = normalized,
                        pakpak = pakpak.trim(),
                        indonesia = indonesia.trim()
                    )
                )
                GPLStore.learnedWord(appContext, pakpak)
                val profile = db.profileDao().getProfile() ?: LearnerProfileEntity()
                db.profileDao().upsertProfile(profile.copy(xp = profile.xp + 3))
                evaluateAchievementsInternal()
            }
        }
    }

    suspend fun toggleFavorite(key: String, type: String, title: String, subtitle: String): Boolean {
        return writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val exists = db.favoriteDao().exists(key)
            if (exists) {
                db.favoriteDao().deleteByKey(key)
            } else {
                db.favoriteDao().insert(
                    FavoriteEntity(key = key, type = type, title = title, subtitle = subtitle)
                )
            }
            // Mirror to legacy pref if matching state differs
            if (GPLStore.isFavorite(appContext, key) != !exists) {
                GPLStore.toggleFavorite(appContext, key)
            }
            evaluateAchievementsInternal()
            !exists
        }
    }

    suspend fun logActivity(
        type: String,
        title: String,
        detail: String = "",
        xpEarned: Int = 0,
        coinsEarned: Int = 0
    ) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            if (xpEarned > 0 || coinsEarned > 0) {
                awardLearningInternal(
                    xp = xpEarned,
                    coins = coinsEarned,
                    coinReason = "$type: $title",
                    historyType = type,
                    historyTitle = title,
                    historyDetail = detail
                )
            } else {
                db.historyDao().insert(
                    HistoryEntity(type = type, title = title, detail = detail)
                )
                GPLStore.addHistory(appContext, type, title, detail)
            }
            evaluateAchievementsInternal()
        }
    }

    suspend fun earnCoins(amount: Int, description: String): Int {
        if (amount <= 0) return db.profileDao().getProfile()?.coins ?: 0
        return writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            db.withTransaction {
                val profile = db.profileDao().getProfile() ?: LearnerProfileEntity()
                val nextBalance = (profile.coins.toLong() + amount).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                db.profileDao().upsertProfile(profile.copy(coins = nextBalance))
                db.coinTransactionDao().insert(
                    CoinTransactionEntity(amount = amount, type = "EARN", description = description)
                )
                GPLCoinManager.addCoins(appContext, amount, description)
                nextBalance
            }
        }
    }

    suspend fun spendCoins(amount: Int, description: String): Boolean {
        if (amount <= 0) return false
        return writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            db.withTransaction {
                val profile = db.profileDao().getProfile() ?: LearnerProfileEntity()
                if (profile.coins < amount) return@withTransaction false
                val nextBalance = profile.coins - amount
                db.profileDao().upsertProfile(profile.copy(coins = nextBalance))
                db.coinTransactionDao().insert(
                    CoinTransactionEntity(amount = -amount, type = "SPEND", description = description)
                )
                GPLCoinManager.spendCoins(appContext, amount, description)
                true
            }
        }
    }

    suspend fun recordWordQuestResult(
        world: QuestWorld,
        level: Int,
        stars: Int,
        score: Int,
        correctCount: Int,
        mistakes: Int,
        passed: Boolean
    ) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            if (passed) {
                PakpakWordQuestProgress.recordLevelResult(
                    appContext,
                    world,
                    level,
                    stars,
                    score,
                    enforceUnlockCheck = false
                )
                val levelKey = "w${world.id}_l$level"
                val prev = db.wordQuestDao().getLevel(levelKey)
                db.wordQuestDao().upsert(
                    WordQuestLevelEntity(
                        levelKey = levelKey,
                        worldId = world.id,
                        level = level,
                        completed = true,
                        bestStars = maxOf(prev?.bestStars ?: 0, stars),
                        bestScore = maxOf(prev?.bestScore ?: 0, score)
                    )
                )
            }
            val summary = db.gameSummaryDao().getById("wordquest") ?: GameSummaryEntity("wordquest")
            val allCompleted = db.wordQuestDao().getAllLevelsSync().count { it.completed }
            db.gameSummaryDao().upsert(
                summary.copy(
                    gamesPlayed = summary.gamesPlayed + 1,
                    bestScore = maxOf(summary.bestScore, score),
                    unlockedLevel = (allCompleted + 1).coerceIn(1, 50),
                    totalCorrect = summary.totalCorrect + correctCount,
                    totalMistakes = summary.totalMistakes + mistakes,
                    updatedAt = System.currentTimeMillis()
                )
            )
            val xp = if (passed) 40 + stars * 15 else 15
            val coins = if (passed) 10 + stars * 5 else 3
            awardLearningInternal(
                xp = xp,
                coins = coins,
                coinReason = "Susun Kata • ${world.title} Lv.$level",
                historyType = "Susun Kata",
                historyTitle = "${world.title} — Level $level",
                historyDetail = if (passed) "Skor $score • $stars Bintang" else "Latihan skor $score",
                correctIncrement = correctCount
            )
            evaluateAchievementsInternal()
        }
    }

    suspend fun recordCocokkanKataResult(
        level: Int,
        score: Int,
        stars: Int,
        matchedPairs: Int,
        mistakes: Int,
        passed: Boolean = stars > 0
    ) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val prefs = appContext.getSharedPreferences("gpl_cocokkan_kata_v1", Context.MODE_PRIVATE)
            val currentUnlocked = prefs.getInt("unlocked_level", 1)
            val nextUnlocked = if (passed) {
                maxOf(currentUnlocked, (level + 1).coerceAtMost(10))
            } else {
                currentUnlocked.coerceIn(1, 10)
            }
            prefs.edit {
                putInt("games_played", prefs.getInt("games_played", 0) + 1)
                putInt("best_score", maxOf(prefs.getInt("best_score", 0), score))
                putInt("unlocked_level", nextUnlocked)
            }

            val summary = db.gameSummaryDao().getById("cocokkan_kata") ?: GameSummaryEntity("cocokkan_kata")
            val mergedUnlocked = if (passed) {
                maxOf(summary.unlockedLevel, nextUnlocked)
            } else {
                summary.unlockedLevel.coerceIn(1, 10)
            }
            db.gameSummaryDao().upsert(
                summary.copy(
                    gamesPlayed = summary.gamesPlayed + 1,
                    bestScore = maxOf(summary.bestScore, score),
                    unlockedLevel = mergedUnlocked,
                    totalCorrect = summary.totalCorrect + matchedPairs,
                    totalMistakes = summary.totalMistakes + mistakes,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (passed) {
                db.completedContentDao().insertIgnore(
                    CompletedContentEntity(
                        contentKey = bonusGameLevelKey("cocokkan_kata", level),
                        type = "GameLevel"
                    )
                )
            }
            val xpEarned = if (passed) 35 + stars * 15 else 15
            val coinsEarned = if (passed) 12 + stars * 6 else 3
            awardLearningInternal(
                xp = xpEarned,
                coins = coinsEarned,
                coinReason = "Cocokkan Kata • Level $level",
                historyType = "Cocokkan Kata",
                historyTitle = "Cocokkan Kata Level $level",
                historyDetail = if (passed) {
                    "Skor $score • $stars Bintang ($matchedPairs pasangan)"
                } else {
                    "Latihan skor $score ($mistakes salah)"
                },
                correctIncrement = matchedPairs
            )
            evaluateAchievementsInternal()
        }
    }

    suspend fun recordSusunKalimatResult(
        level: Int,
        score: Int,
        stars: Int,
        correctCount: Int,
        mistakes: Int,
        passed: Boolean = stars > 0
    ) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val prefs = appContext.getSharedPreferences("gpl_susun_kalimat_v1", Context.MODE_PRIVATE)
            val currentUnlocked = prefs.getInt("unlocked_level", 1)
            val nextUnlocked = if (passed) {
                maxOf(currentUnlocked, (level + 1).coerceAtMost(10))
            } else {
                currentUnlocked.coerceIn(1, 10)
            }
            prefs.edit {
                putInt("games_played", prefs.getInt("games_played", 0) + 1)
                putInt("best_score", maxOf(prefs.getInt("best_score", 0), score))
                putInt("unlocked_level", nextUnlocked)
            }

            val summary = db.gameSummaryDao().getById("susun_kalimat") ?: GameSummaryEntity("susun_kalimat")
            val mergedUnlocked = if (passed) {
                maxOf(summary.unlockedLevel, nextUnlocked)
            } else {
                summary.unlockedLevel.coerceIn(1, 10)
            }
            db.gameSummaryDao().upsert(
                summary.copy(
                    gamesPlayed = summary.gamesPlayed + 1,
                    bestScore = maxOf(summary.bestScore, score),
                    unlockedLevel = mergedUnlocked,
                    totalCorrect = summary.totalCorrect + correctCount,
                    totalMistakes = summary.totalMistakes + mistakes,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (passed) {
                db.completedContentDao().insertIgnore(
                    CompletedContentEntity(
                        contentKey = bonusGameLevelKey("susun_kalimat", level),
                        type = "GameLevel"
                    )
                )
            }
            val xpEarned = if (passed) 40 + stars * 15 else 15
            val coinsEarned = if (passed) 12 + stars * 6 else 3
            awardLearningInternal(
                xp = xpEarned,
                coins = coinsEarned,
                coinReason = "Susun Kalimat • Level $level",
                historyType = "Susun Kalimat",
                historyTitle = "Susun Kalimat Level $level",
                historyDetail = if (passed) {
                    "Skor $score • $stars Bintang"
                } else {
                    "Latihan skor $score ($correctCount benar)"
                },
                correctIncrement = correctCount
            )
            evaluateAchievementsInternal()
        }
    }

    suspend fun recordQuizSession(
        modeTitle: String,
        score: Int,
        totalQuestions: Int,
        correctAnswers: Int
    ) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val quizPrefs = appContext.getSharedPreferences("quiz_results", Context.MODE_PRIVATE)
            quizPrefs.edit {
                putInt("quiz_count", quizPrefs.getInt("quiz_count", 0) + 1)
                putInt("best_score", maxOf(quizPrefs.getInt("best_score", 0), score))
            }

            val summary = db.gameSummaryDao().getById("quiz") ?: GameSummaryEntity("quiz")
            db.gameSummaryDao().upsert(
                summary.copy(
                    gamesPlayed = summary.gamesPlayed + 1,
                    bestScore = maxOf(summary.bestScore, score),
                    totalCorrect = summary.totalCorrect + correctAnswers,
                    totalMistakes = summary.totalMistakes + (totalQuestions - correctAnswers).coerceAtLeast(0),
                    updatedAt = System.currentTimeMillis()
                )
            )
            val xp = 20 + correctAnswers * 8
            val coins = (correctAnswers * 2).coerceAtLeast(4)
            awardLearningInternal(
                xp = xp,
                coins = coins,
                coinReason = "Kuis: $modeTitle",
                historyType = "Evaluasi",
                historyTitle = modeTitle,
                historyDetail = "Benar $correctAnswers/$totalQuestions • Nilai $score%",
                correctIncrement = correctAnswers
            )
            evaluateAchievementsInternal()
        }
    }

    suspend fun clearLearningHistory() {
        writeMutex.withLock {
            db.historyDao().clearAll()
            GPLStore.clearHistory(appContext)
        }
    }

    suspend fun clearCoinTransactions() {
        writeMutex.withLock {
            db.coinTransactionDao().clearAll()
            GPLCoinManager.clearTransactions(appContext)
        }
    }

    suspend fun unlockBonusGame(gameId: String, viaAd: Boolean) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val current = bonusUnlockPrefs.getStringSet("unlocked_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
            if (current.add(gameId)) {
                bonusUnlockPrefs.edit { putStringSet("unlocked_ids", current) }
                _unlockedBonusGamesFlow.value = current.toSet() + ALL_BONUS_GAME_IDS
                val title = when (gameId) {
                    "tebak_gambar" -> "Tebak Gambar Budaya"
                    "puzzle_gambar" -> "Puzzle Gambar Pakpak"
                    "teka_teki" -> "Teka-Teki Pakpak"
                    else -> gameId
                }
                db.historyDao().insert(
                    HistoryEntity(
                        type = "Akses Game",
                        title = "Membuka $title",
                        detail = if (viaAd) "Dibuka melalui iklan berhadiah" else "Dibuka dengan koin belajar"
                    )
                )
            }
        }
    }

    suspend fun recordBonusGameResult(
        gameId: String,
        level: Int,
        maxLevel: Int,
        score: Int,
        stars: Int,
        correctCount: Int,
        mistakes: Int,
        passed: Boolean,
        historyType: String,
        historyTitle: String,
        detail: String
    ) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val summary = db.gameSummaryDao().getById(gameId) ?: GameSummaryEntity(gameId = gameId)
            val nextUnlocked = if (passed) {
                maxOf(summary.unlockedLevel, (level + 1).coerceAtMost(maxLevel))
            } else {
                summary.unlockedLevel.coerceIn(1, maxLevel)
            }
            db.gameSummaryDao().upsert(
                summary.copy(
                    gamesPlayed = summary.gamesPlayed + 1,
                    bestScore = maxOf(summary.bestScore, score),
                    unlockedLevel = nextUnlocked,
                    totalCorrect = summary.totalCorrect + correctCount,
                    totalMistakes = summary.totalMistakes + mistakes,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (passed) {
                db.completedContentDao().insertIgnore(
                    CompletedContentEntity(
                        contentKey = bonusGameLevelKey(gameId, level),
                        type = "GameLevel"
                    )
                )
            }
            val xp = if (passed) 40 + stars * 15 else 15
            val coins = if (passed) 12 + stars * 6 else 3
            awardLearningInternal(
                xp = xp,
                coins = coins,
                coinReason = "$historyType • Level $level",
                historyType = historyType,
                historyTitle = historyTitle,
                historyDetail = detail,
                correctIncrement = correctCount
            )
            evaluateAchievementsInternal()
        }
    }

    suspend fun resetGameProgress(gameId: String) {
        writeMutex.withLock {
            when (gameId) {
                "wordquest" -> {
                    db.wordQuestDao().clearAll()
                    appContext.getSharedPreferences("gpl_word_quest_progress_v1", Context.MODE_PRIVATE)
                        .edit { clear() }
                }
                "cocokkan_kata" -> {
                    appContext.getSharedPreferences("gpl_cocokkan_kata_v1", Context.MODE_PRIVATE)
                        .edit { clear() }
                }
                "susun_kalimat" -> {
                    appContext.getSharedPreferences("gpl_susun_kalimat_v1", Context.MODE_PRIVATE)
                        .edit { clear() }
                }
            }
            db.completedContentDao().deleteByPrefix("game:$gameId:level:%")
            val resetMetaKey = when (gameId) {
                "tebak_gambar" -> TEBAK_GAMBAR_BACKFILL_KEY
                "puzzle_gambar" -> PUZZLE_GAMBAR_BACKFILL_KEY
                "cocokkan_kata" -> COCOKKAN_KATA_BACKFILL_KEY
                "susun_kalimat" -> SUSUN_KALIMAT_BACKFILL_KEY
                "teka_teki" -> TEKA_TEKI_BACKFILL_KEY
                else -> null
            }
            if (resetMetaKey != null) {
                db.completedContentDao().insertIgnore(
                    CompletedContentEntity(
                        contentKey = resetMetaKey,
                        type = "Meta"
                    )
                )
            }
            db.gameSummaryDao().upsert(GameSummaryEntity(gameId = gameId))
            evaluateAchievementsInternal()
        }
    }

    suspend fun saveCustomPuzzlePhoto(photo: CustomPuzzlePhotoEntity) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            db.customPuzzleDao().upsertPhoto(photo)
        }
    }

    suspend fun recordCustomPuzzleSession(
        photoId: String,
        photoTitle: String,
        mode: String,
        cols: Int,
        rows: Int,
        status: String,
        moves: Int,
        elapsedSeconds: Int,
        mistakes: Int
    ): Pair<Boolean, Boolean> = writeMutex.withLock {
        LegacyMigrationHelper.migrateIfNeeded(appContext, db)
        val now = System.currentTimeMillis()
        val cleanMoves = moves.coerceAtLeast(0)
        val cleanElapsed = elapsedSeconds.coerceAtLeast(0)
        val cleanMistakes = mistakes.coerceAtLeast(0)
        val recordKey = "${photoId}_${mode}_${cols}x${rows}"
        val prev = db.customPuzzleDao().getRecord(recordKey)

        val completed = status == "COMPLETED"
        val isNewBestTime = completed && (prev?.bestTimeSeconds == null || cleanElapsed < prev.bestTimeSeconds)
        val isNewBestMoves = completed && (prev?.bestMoves == null || cleanMoves < prev.bestMoves)

        val updatedRecord = CustomPuzzleRecordEntity(
            recordKey = recordKey,
            photoId = photoId,
            mode = mode,
            cols = cols,
            rows = rows,
            bestTimeSeconds = if (isNewBestTime) cleanElapsed else prev?.bestTimeSeconds,
            bestTimeAchievedAt = if (isNewBestTime) now else prev?.bestTimeAchievedAt,
            bestMoves = if (isNewBestMoves) cleanMoves else prev?.bestMoves,
            bestMovesAchievedAt = if (isNewBestMoves) now else prev?.bestMovesAchievedAt,
            attempts = (prev?.attempts ?: 0) + 1,
            completions = (prev?.completions ?: 0) + if (completed) 1 else 0,
            updatedAt = now
        )
        db.customPuzzleDao().upsertRecord(updatedRecord)
        db.customPuzzleDao().insertSession(
            CustomPuzzleSessionEntity(
                photoId = photoId,
                photoTitle = photoTitle,
                mode = mode,
                cols = cols,
                rows = rows,
                status = status,
                moves = cleanMoves,
                elapsedSeconds = cleanElapsed,
                mistakes = cleanMistakes,
                isNewBestTime = isNewBestTime,
                isNewBestMoves = isNewBestMoves,
                finishedAt = now
            )
        )
        db.customPuzzleDao().getPhoto(photoId)?.let { photo ->
            db.customPuzzleDao().upsertPhoto(photo.copy(lastPlayedAt = now))
        }
        isNewBestTime to isNewBestMoves
    }

    suspend fun deleteCustomPuzzlePhoto(photoId: String) {
        writeMutex.withLock {
            LegacyMigrationHelper.migrateIfNeeded(appContext, db)
            val existing = db.customPuzzleDao().getPhoto(photoId)
            db.customPuzzleDao().deleteSessionsForPhoto(photoId)
            db.customPuzzleDao().deleteRecordsForPhoto(photoId)
            db.customPuzzleDao().deletePhotoById(photoId)
            if (existing != null) {
                com.gopakpak.learn.puzzle.CustomPuzzleStorage.deletePhotoFiles(
                    imagePath = existing.imagePath,
                    thumbPath = existing.thumbPath
                )
            }
        }
    }

    private suspend fun awardLearningInternal(
        xp: Int,
        coins: Int,
        coinReason: String,
        historyType: String,
        historyTitle: String,
        historyDetail: String,
        correctIncrement: Int = 0
    ) {
        touchDailyStreakInternal()
        val profile = db.profileDao().getProfile() ?: LearnerProfileEntity()
        val nextCoins = (profile.coins.toLong() + coins).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        db.profileDao().upsertProfile(
            profile.copy(
                xp = profile.xp + xp.coerceAtLeast(0),
                coins = nextCoins,
                totalCorrectAnswers = profile.totalCorrectAnswers + correctIncrement.coerceAtLeast(0),
                totalSessions = profile.totalSessions + 1
            )
        )
        if (coins > 0) {
            db.coinTransactionDao().insert(
                CoinTransactionEntity(amount = coins, type = "EARN", description = coinReason)
            )
            GPLCoinManager.addCoins(appContext, coins, coinReason)
        }
        db.historyDao().insert(
            HistoryEntity(
                type = historyType,
                title = historyTitle,
                detail = historyDetail,
                xpEarned = xp,
                coinsEarned = coins
            )
        )
        GPLStore.addHistory(appContext, historyType, historyTitle, historyDetail)
    }

    private suspend fun touchDailyStreakInternal() {
        val today = localEpochDay()
        val profile = db.profileDao().getProfile() ?: LearnerProfileEntity(lastActiveEpochDay = today)
        val nextStreak = calculateNextStreak(
            lastActiveEpochDay = profile.lastActiveEpochDay,
            todayEpochDay = today,
            currentStreakDays = profile.streakDays
        )
        if (nextStreak != profile.streakDays || profile.lastActiveEpochDay != today) {
            db.profileDao().upsertProfile(
                profile.copy(streakDays = nextStreak, lastActiveEpochDay = today)
            )
        }
    }

    private suspend fun evaluateAchievementsInternal() {
        val profile = db.profileDao().getProfile() ?: LearnerProfileEntity()
        val learnedCount = db.learnedWordDao().count()
        val favCount = db.favoriteDao().count()
        val wqLevels = db.wordQuestDao().getAllLevelsSync()
        val wqCompletedCount = wqLevels.count { it.completed }
        val wqStars = wqLevels.sumOf { it.bestStars }
        val ckPlayed = db.gameSummaryDao().getById("cocokkan_kata")?.gamesPlayed ?: 0
        val skPlayed = db.gameSummaryDao().getById("susun_kalimat")?.gamesPlayed ?: 0
        val existing = db.achievementDao().getAllSync().associateBy { it.id }

        val updated = LegacyMigrationHelper.defaultAchievementCatalog().map { template ->
            val progress = when (template.id) {
                "first_step" -> profile.totalSessions
                "vocab_collector", "vocab_master" -> learnedCount
                "wordquest_pioneer" -> wqCompletedCount
                "star_hunter" -> wqStars
                "matcher_pro" -> ckPlayed
                "sentence_builder" -> skPlayed
                "umpama_lover" -> favCount
                "streak_3" -> profile.streakDays
                "xp_1000" -> profile.xp
                else -> 0
            }
            val prev = existing[template.id]
            val unlocked = (prev?.unlocked == true) || progress >= template.target
            template.copy(
                unlocked = unlocked,
                unlockedAt = if (unlocked) (prev?.unlockedAt ?: System.currentTimeMillis()) else null,
                progress = progress.coerceAtMost(template.target)
            )
        }
        db.achievementDao().upsertAll(updated)
    }

    private suspend fun ensureBonusGameCompletionsBackfilledInternal() {
        if (!db.completedContentDao().exists(TEBAK_GAMBAR_BACKFILL_KEY)) {
            val summary = db.gameSummaryDao().getById("tebak_gambar")
            if (summary != null) {
                if (summary.unlockedLevel >= 2) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("tebak_gambar", 1),
                            type = "GameLevel"
                        )
                    )
                }
                if (summary.unlockedLevel >= 3) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("tebak_gambar", 2),
                            type = "GameLevel"
                        )
                    )
                }
                if (db.historyDao().existsMatching("Game Budaya", "Tebak Gambar Budaya Lv.3", "%bintang%")) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("tebak_gambar", 3),
                            type = "GameLevel"
                        )
                    )
                }
            }
            db.completedContentDao().insertIgnore(
                CompletedContentEntity(
                    contentKey = TEBAK_GAMBAR_BACKFILL_KEY,
                    type = "Meta"
                )
            )
        }

        if (!db.completedContentDao().exists(PUZZLE_GAMBAR_BACKFILL_KEY)) {
            val puzzleSummary = db.gameSummaryDao().getById("puzzle_gambar")
            if (puzzleSummary != null) {
                val maxPrevCompleted = (puzzleSummary.unlockedLevel - 1).coerceIn(0, 9)
                for (lvl in 1..maxPrevCompleted) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("puzzle_gambar", lvl),
                            type = "GameLevel"
                        )
                    )
                }
                if (db.historyDao().existsMatching("Game Budaya", "Puzzle Gambar Tahap 10", "%bintang%")) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("puzzle_gambar", 10),
                            type = "GameLevel"
                        )
                    )
                }
            }
            db.completedContentDao().insertIgnore(
                CompletedContentEntity(
                    contentKey = PUZZLE_GAMBAR_BACKFILL_KEY,
                    type = "Meta"
                )
            )
        }

        if (!db.completedContentDao().exists(COCOKKAN_KATA_BACKFILL_KEY)) {
            val ckSummary = db.gameSummaryDao().getById("cocokkan_kata")
            if (ckSummary != null) {
                val maxPrevCompleted = (ckSummary.unlockedLevel - 1).coerceIn(0, 9)
                for (lvl in 1..maxPrevCompleted) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("cocokkan_kata", lvl),
                            type = "GameLevel"
                        )
                    )
                }
                if (db.historyDao().existsMatching("Cocokkan Kata", "Cocokkan Kata Level 10", "%Bintang%")) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("cocokkan_kata", 10),
                            type = "GameLevel"
                        )
                    )
                }
            }
            db.completedContentDao().insertIgnore(
                CompletedContentEntity(
                    contentKey = COCOKKAN_KATA_BACKFILL_KEY,
                    type = "Meta"
                )
            )
        }

        if (!db.completedContentDao().exists(SUSUN_KALIMAT_BACKFILL_KEY)) {
            val skSummary = db.gameSummaryDao().getById("susun_kalimat")
            if (skSummary != null) {
                val maxPrevCompleted = (skSummary.unlockedLevel - 1).coerceIn(0, 9)
                for (lvl in 1..maxPrevCompleted) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("susun_kalimat", lvl),
                            type = "GameLevel"
                        )
                    )
                }
                if (db.historyDao().existsMatching("Susun Kalimat", "Susun Kalimat Level 10", "%Bintang%")) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("susun_kalimat", 10),
                            type = "GameLevel"
                        )
                    )
                }
            }
            db.completedContentDao().insertIgnore(
                CompletedContentEntity(
                    contentKey = SUSUN_KALIMAT_BACKFILL_KEY,
                    type = "Meta"
                )
            )
        }

        if (!db.completedContentDao().exists(TEKA_TEKI_BACKFILL_KEY)) {
            val ttSummary = db.gameSummaryDao().getById("teka_teki")
            if (ttSummary != null) {
                val maxPrevCompleted = (ttSummary.unlockedLevel - 1).coerceIn(0, 2)
                for (lvl in 1..maxPrevCompleted) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("teka_teki", lvl),
                            type = "GameLevel"
                        )
                    )
                }
                if (db.historyDao().existsMatching("Game Logika", "Teka-Teki Pakpak Lv.3", "%bintang%")) {
                    db.completedContentDao().insertIgnore(
                        CompletedContentEntity(
                            contentKey = bonusGameLevelKey("teka_teki", 3),
                            type = "GameLevel"
                        )
                    )
                }
            }
            db.completedContentDao().insertIgnore(
                CompletedContentEntity(
                    contentKey = TEKA_TEKI_BACKFILL_KEY,
                    type = "Meta"
                )
            )
        }
    }

    companion object {
        val ALL_BONUS_GAME_IDS: Set<String> = setOf("tebak_gambar", "puzzle_gambar", "teka_teki")
        private const val TEBAK_GAMBAR_BACKFILL_KEY = "meta:tebak_gambar:v1_backfilled"
        private const val PUZZLE_GAMBAR_BACKFILL_KEY = "meta:puzzle_gambar:v1_backfilled"
        private const val COCOKKAN_KATA_BACKFILL_KEY = "meta:cocokkan_kata:v1_backfilled"
        private const val SUSUN_KALIMAT_BACKFILL_KEY = "meta:susun_kalimat:v1_backfilled"
        private const val TEKA_TEKI_BACKFILL_KEY = "meta:teka_teki:v1_backfilled"

        fun bonusGameLevelKey(gameId: String, level: Int): String = "game:$gameId:level:$level"

        @Volatile
        private var INSTANCE: GplRepository? = null

        fun getInstance(context: Context): GplRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GplRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun localEpochDay(
            timeMillis: Long = System.currentTimeMillis(),
            timeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val offset = timeZone.getOffset(timeMillis).toLong()
            return Math.floorDiv(timeMillis + offset, TimeUnit.DAYS.toMillis(1))
        }

        fun calculateNextStreak(
            lastActiveEpochDay: Long,
            todayEpochDay: Long,
            currentStreakDays: Int
        ): Int = when {
            lastActiveEpochDay <= 0L -> 1
            lastActiveEpochDay >= todayEpochDay -> currentStreakDays.coerceAtLeast(1)
            lastActiveEpochDay == todayEpochDay - 1L -> currentStreakDays.coerceAtLeast(1) + 1
            else -> 1
        }

        fun levelFromXp(xp: Int): Int = 1 + (xp.coerceAtLeast(0) / 200)
        fun xpIntoCurrentLevel(xp: Int): Int = xp.coerceAtLeast(0) % 200
        const val XP_PER_LEVEL = 200

        fun titleForLevel(level: Int): String = when {
            level >= 11 -> "Empu Budaya Pakpak"
            level >= 8 -> "Penutur Cakap"
            level >= 5 -> "Penjelajah Kata"
            level >= 3 -> "Sahabat Pakpak"
            else -> "Tunas Bahasa"
        }
    }
}
