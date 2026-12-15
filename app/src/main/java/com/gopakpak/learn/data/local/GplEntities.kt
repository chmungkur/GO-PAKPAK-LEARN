package com.gopakpak.learn.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "learner_profile")
data class LearnerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Sahabat Pakpak",
    val avatarEmoji: String = "🌿",
    val xp: Int = 0,
    val coins: Int = 100,
    val streakDays: Int = 1,
    val lastActiveEpochDay: Long = 0L,
    val totalCorrectAnswers: Int = 0,
    val totalSessions: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val darkMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val bgmEnabled: Boolean = false,
    val sfxVolume: Float = 0.85f,
    val bgmVolume: Float = 0.35f,
    val fontScalePreset: Int = 1, // 0 = Kecil, 1 = Normal, 2 = Besar
    val dailyGoalXp: Int = 100,
    val remindersEnabled: Boolean = false,
    val legacyMigrated: Boolean = false
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean = false,
    val progressPercent: Int = 0,
    val rewardClaimed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val key: String,
    val type: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String,
    val title: String,
    val detail: String,
    val xpEarned: Int = 0,
    val coinsEarned: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amount: Int,
    val type: String,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "word_quest_levels")
data class WordQuestLevelEntity(
    @PrimaryKey val levelKey: String, // e.g. w1_l1
    val worldId: Int,
    val level: Int,
    val completed: Boolean,
    val bestStars: Int,
    val bestScore: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_summaries")
data class GameSummaryEntity(
    @PrimaryKey val gameId: String,
    val gamesPlayed: Int = 0,
    val bestScore: Int = 0,
    val unlockedLevel: Int = 1,
    val totalCorrect: Int = 0,
    val totalMistakes: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val unlocked: Boolean = false,
    val unlockedAt: Long? = null,
    val progress: Int = 0,
    val target: Int = 1
)

@Entity(tableName = "learned_words")
data class LearnedWordEntity(
    @PrimaryKey val normalizedWord: String,
    val pakpak: String,
    val indonesia: String,
    val learnedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "completed_content")
data class CompletedContentEntity(
    @PrimaryKey val contentKey: String,
    val type: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_puzzle_photos")
data class CustomPuzzlePhotoEntity(
    @PrimaryKey val photoId: String,
    val title: String,
    val imagePath: String,
    val thumbPath: String,
    val sourceType: String,
    val defaultMode: String,
    val defaultCols: Int,
    val defaultRows: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long? = null
)

@Entity(tableName = "custom_puzzle_records")
data class CustomPuzzleRecordEntity(
    @PrimaryKey val recordKey: String,
    val photoId: String,
    val mode: String,
    val cols: Int,
    val rows: Int,
    val bestTimeSeconds: Int? = null,
    val bestTimeAchievedAt: Long? = null,
    val bestMoves: Int? = null,
    val bestMovesAchievedAt: Long? = null,
    val attempts: Int = 0,
    val completions: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_puzzle_sessions")
data class CustomPuzzleSessionEntity(
    @PrimaryKey(autoGenerate = true) val sessionId: Long = 0L,
    val photoId: String,
    val photoTitle: String,
    val mode: String,
    val cols: Int,
    val rows: Int,
    val status: String,
    val moves: Int,
    val elapsedSeconds: Int,
    val mistakes: Int,
    val isNewBestTime: Boolean = false,
    val isNewBestMoves: Boolean = false,
    val finishedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "encyclopedia_bookmarks")
data class EncyclopediaBookmarkEntity(
    @PrimaryKey val articleId: String,
    val title: String,
    val categoryName: String,
    val savedAt: Long = System.currentTimeMillis(),
    val lastReadAt: Long? = null
)

@Entity(tableName = "encyclopedia_favorites")
data class EncyclopediaFavoriteEntity(
    @PrimaryKey val articleId: String,
    val title: String,
    val categoryName: String,
    val summary: String,
    val favoritedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "encyclopedia_reading_progress")
data class EncyclopediaReadingProgressEntity(
    @PrimaryKey val articleId: String,
    val lastSectionId: String,
    val lastSectionTitle: String,
    val scrollItemIndex: Int = 0,
    val scrollItemOffset: Int = 0,
    val progressPercent: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "encyclopedia_history")
data class EncyclopediaHistoryEntity(
    @PrimaryKey val articleId: String,
    val title: String,
    val categoryName: String,
    val lastSectionTitle: String,
    val progressPercent: Int = 0,
    val lastReadAt: Long = System.currentTimeMillis()
)

