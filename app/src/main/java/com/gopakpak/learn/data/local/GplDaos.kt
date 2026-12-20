package com.gopakpak.learn.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM learner_profile WHERE id = 1")
    fun observeProfile(): Flow<LearnerProfileEntity?>

    @Query("SELECT * FROM learner_profile WHERE id = 1")
    suspend fun getProfile(): LearnerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LearnerProfileEntity)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun getSettings(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)
}

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun getById(lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LessonProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<LessonProgressEntity>)

    @Query("DELETE FROM lesson_progress")
    suspend fun clearAll()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE key = :key)")
    suspend fun exists(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE key = :key")
    suspend fun deleteByKey(key: String)

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun count(): Int
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM learning_history ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 80): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HistoryEntity>)

    @Query("SELECT EXISTS(SELECT 1 FROM learning_history WHERE type = :type AND title = :title AND detail LIKE :detailPattern)")
    suspend fun existsMatching(type: String, title: String, detailPattern: String): Boolean

    @Query("SELECT COUNT(*) FROM learning_history WHERE type = :type AND detail LIKE :detailPattern")
    suspend fun countMatching(type: String, detailPattern: String): Int

    @Query("SELECT COUNT(*) FROM learning_history")
    suspend fun count(): Int

    @Query("DELETE FROM learning_history")
    suspend fun clearAll()
}

@Dao
interface CoinTransactionDao {
    @Query("SELECT * FROM coin_transactions ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<CoinTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CoinTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CoinTransactionEntity>)

    @Query("SELECT COUNT(*) FROM coin_transactions")
    suspend fun count(): Int

    @Query("DELETE FROM coin_transactions")
    suspend fun clearAll()
}

@Dao
interface WordQuestDao {
    @Query("SELECT * FROM word_quest_levels ORDER BY worldId ASC, level ASC")
    fun observeAllLevels(): Flow<List<WordQuestLevelEntity>>

    @Query("SELECT * FROM word_quest_levels WHERE levelKey = :key")
    suspend fun getLevel(key: String): WordQuestLevelEntity?

    @Query("SELECT * FROM word_quest_levels")
    suspend fun getAllLevelsSync(): List<WordQuestLevelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WordQuestLevelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WordQuestLevelEntity>)

    @Query("DELETE FROM word_quest_levels")
    suspend fun clearAll()
}

@Dao
interface GameSummaryDao {
    @Query("SELECT * FROM game_summaries")
    fun observeAll(): Flow<List<GameSummaryEntity>>

    @Query("SELECT * FROM game_summaries WHERE gameId = :gameId")
    suspend fun getById(gameId: String): GameSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: GameSummaryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(summaries: List<GameSummaryEntity>)

    @Query("DELETE FROM game_summaries")
    suspend fun clearAll()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY unlocked DESC, id ASC")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllSync(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AchievementEntity>)
}

@Dao
interface LearnedWordDao {
    @Query("SELECT * FROM learned_words ORDER BY learnedAt DESC")
    fun observeAll(): Flow<List<LearnedWordEntity>>

    @Query("SELECT COUNT(*) FROM learned_words")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM learned_words")
    suspend fun count(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM learned_words WHERE normalizedWord = :normalizedWord)")
    suspend fun exists(normalizedWord: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: LearnedWordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<LearnedWordEntity>)
}

@Dao
interface CompletedContentDao {
    @Query("SELECT contentKey FROM completed_content")
    fun observeAllKeys(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM completed_content WHERE contentKey = :key)")
    suspend fun exists(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: CompletedContentEntity)

    @Query("SELECT COUNT(*) FROM completed_content WHERE contentKey LIKE :prefix")
    suspend fun countByPrefix(prefix: String): Int

    @Query("DELETE FROM completed_content WHERE contentKey LIKE :prefix")
    suspend fun deleteByPrefix(prefix: String)
}

@Dao
interface CustomPuzzleDao {
    @Query("SELECT * FROM custom_puzzle_photos ORDER BY createdAt DESC")
    fun observePhotos(): Flow<List<CustomPuzzlePhotoEntity>>

    @Query("SELECT * FROM custom_puzzle_photos WHERE photoId = :photoId")
    suspend fun getPhoto(photoId: String): CustomPuzzlePhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhoto(photo: CustomPuzzlePhotoEntity)

    @Query("DELETE FROM custom_puzzle_photos WHERE photoId = :photoId")
    suspend fun deletePhotoById(photoId: String)

    @Query("SELECT * FROM custom_puzzle_records ORDER BY updatedAt DESC")
    fun observeRecords(): Flow<List<CustomPuzzleRecordEntity>>

    @Query("SELECT * FROM custom_puzzle_records WHERE recordKey = :recordKey")
    suspend fun getRecord(recordKey: String): CustomPuzzleRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: CustomPuzzleRecordEntity)

    @Query("DELETE FROM custom_puzzle_records WHERE photoId = :photoId")
    suspend fun deleteRecordsForPhoto(photoId: String)

    @Query("SELECT * FROM custom_puzzle_sessions ORDER BY finishedAt DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int = 80): Flow<List<CustomPuzzleSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: CustomPuzzleSessionEntity)

    @Query("DELETE FROM custom_puzzle_sessions WHERE photoId = :photoId")
    suspend fun deleteSessionsForPhoto(photoId: String)
}

@Dao
interface EncyclopediaDao {
    @Query("SELECT * FROM encyclopedia_bookmarks ORDER BY savedAt DESC")
    fun observeBookmarks(): Flow<List<EncyclopediaBookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM encyclopedia_bookmarks WHERE articleId = :articleId)")
    suspend fun isBookmarked(articleId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: EncyclopediaBookmarkEntity)

    @Query("UPDATE encyclopedia_bookmarks SET lastReadAt = :lastReadAt WHERE articleId = :articleId")
    suspend fun updateBookmarkLastRead(articleId: String, lastReadAt: Long)

    @Query("DELETE FROM encyclopedia_bookmarks WHERE articleId = :articleId")
    suspend fun deleteBookmark(articleId: String)

    @Query("SELECT * FROM encyclopedia_favorites ORDER BY favoritedAt DESC")
    fun observeFavorites(): Flow<List<EncyclopediaFavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM encyclopedia_favorites WHERE articleId = :articleId)")
    suspend fun isFavorite(articleId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(favorite: EncyclopediaFavoriteEntity)

    @Query("DELETE FROM encyclopedia_favorites WHERE articleId = :articleId")
    suspend fun deleteFavorite(articleId: String)

    @Query("SELECT * FROM encyclopedia_reading_progress")
    fun observeAllProgress(): Flow<List<EncyclopediaReadingProgressEntity>>

    @Query("SELECT * FROM encyclopedia_reading_progress WHERE articleId = :articleId")
    suspend fun getProgress(articleId: String): EncyclopediaReadingProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: EncyclopediaReadingProgressEntity)

    @Query("DELETE FROM encyclopedia_reading_progress WHERE articleId = :articleId")
    suspend fun deleteProgress(articleId: String)

    @Query("SELECT * FROM encyclopedia_history ORDER BY lastReadAt DESC LIMIT :limit")
    fun observeHistory(limit: Int = 100): Flow<List<EncyclopediaHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(history: EncyclopediaHistoryEntity)

    @Query("DELETE FROM encyclopedia_history WHERE articleId = :articleId")
    suspend fun deleteHistoryItem(articleId: String)

    @Query("DELETE FROM encyclopedia_history")
    suspend fun clearHistory()
}

