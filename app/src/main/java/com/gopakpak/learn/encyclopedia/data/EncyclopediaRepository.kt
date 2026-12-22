package com.gopakpak.learn.encyclopedia.data

import android.content.Context
import androidx.room.withTransaction
import com.gopakpak.learn.data.local.EncyclopediaBookmarkEntity
import com.gopakpak.learn.data.local.EncyclopediaFavoriteEntity
import com.gopakpak.learn.data.local.EncyclopediaHistoryEntity
import com.gopakpak.learn.data.local.EncyclopediaReadingProgressEntity
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.encyclopedia.model.EncyclopediaArticle
import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSongsCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaStoriesCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSupportingContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class EncyclopediaRepository(
    context: Context,
    private val db: GplDatabase = GplDatabase.getInstance(context.applicationContext)
) {
    private val appContext = context.applicationContext
    private val dao = db.encyclopediaDao()

    val bookmarksFlow: Flow<List<EncyclopediaBookmarkEntity>> = dao.observeBookmarks()
    val favoritesFlow: Flow<List<EncyclopediaFavoriteEntity>> = dao.observeFavorites()
    val progressMapFlow: Flow<Map<String, EncyclopediaReadingProgressEntity>> =
        dao.observeAllProgress().map { list -> list.associateBy { it.articleId } }
    val historyFlow: Flow<List<EncyclopediaHistoryEntity>> = dao.observeHistory()

    suspend fun loadManifest(): EncyclopediaManifest = EncyclopediaContentLoader.loadManifest(appContext)

    suspend fun loadSupporting(): EncyclopediaSupportingContent = EncyclopediaContentLoader.loadSupporting(appContext)

    suspend fun loadStories(): EncyclopediaStoriesCatalog = EncyclopediaContentLoader.loadStories(appContext)

    suspend fun loadSongs(): EncyclopediaSongsCatalog = EncyclopediaContentLoader.loadSongs(appContext)

    suspend fun toggleBookmark(article: EncyclopediaArticle, nowMs: Long = System.currentTimeMillis()): Boolean =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val existing = dao.isBookmarked(article.id)
                if (existing) {
                    dao.deleteBookmark(article.id)
                    false
                } else {
                    val progress = dao.getProgress(article.id)
                    dao.upsertBookmark(
                        EncyclopediaBookmarkEntity(
                            articleId = article.id,
                            title = article.title,
                            categoryName = article.categoryName,
                            savedAt = nowMs,
                            lastReadAt = progress?.updatedAt ?: nowMs
                        )
                    )
                    true
                }
            }
        }

    suspend fun toggleFavorite(article: EncyclopediaArticle, nowMs: Long = System.currentTimeMillis()): Boolean =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val existing = dao.isFavorite(article.id)
                if (existing) {
                    dao.deleteFavorite(article.id)
                    false
                } else {
                    dao.upsertFavorite(
                        EncyclopediaFavoriteEntity(
                            articleId = article.id,
                            title = article.title,
                            categoryName = article.categoryName,
                            summary = article.summary,
                            favoritedAt = nowMs
                        )
                    )
                    true
                }
            }
        }

    suspend fun recordArticleOpened(article: EncyclopediaArticle, nowMs: Long = System.currentTimeMillis()) =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val existingProgress = dao.getProgress(article.id)
                val sectionTitle = existingProgress?.lastSectionTitle?.ifBlank { "Pengantar" } ?: "Pengantar"
                val progressPct = existingProgress?.progressPercent ?: 0
                dao.upsertHistory(
                    EncyclopediaHistoryEntity(
                        articleId = article.id,
                        title = article.title,
                        categoryName = article.categoryName,
                        lastSectionTitle = sectionTitle,
                        progressPercent = progressPct,
                        lastReadAt = nowMs
                    )
                )
                if (dao.isBookmarked(article.id)) {
                    dao.updateBookmarkLastRead(article.id, nowMs)
                }
            }
        }

    suspend fun saveReadingProgress(
        article: EncyclopediaArticle,
        lastSectionId: String,
        lastSectionTitle: String,
        scrollItemIndex: Int,
        scrollItemOffset: Int,
        progressPercent: Int,
        nowMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        val clampedPct = progressPercent.coerceIn(0, 100)
        val safeSectionTitle = lastSectionTitle.ifBlank { "Pengantar" }
        db.withTransaction {
            dao.upsertProgress(
                EncyclopediaReadingProgressEntity(
                    articleId = article.id,
                    lastSectionId = lastSectionId,
                    lastSectionTitle = safeSectionTitle,
                    scrollItemIndex = scrollItemIndex.coerceAtLeast(0),
                    scrollItemOffset = scrollItemOffset.coerceAtLeast(0),
                    progressPercent = clampedPct,
                    updatedAt = nowMs
                )
            )
            dao.upsertHistory(
                EncyclopediaHistoryEntity(
                    articleId = article.id,
                    title = article.title,
                    categoryName = article.categoryName,
                    lastSectionTitle = safeSectionTitle,
                    progressPercent = clampedPct,
                    lastReadAt = nowMs
                )
            )
            if (dao.isBookmarked(article.id)) {
                dao.updateBookmarkLastRead(article.id, nowMs)
            }
        }
    }

    suspend fun getReadingProgress(articleId: String): EncyclopediaReadingProgressEntity? =
        withContext(Dispatchers.IO) {
            dao.getProgress(articleId)
        }

    suspend fun removeBookmarkById(articleId: String) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(articleId)
    }

    suspend fun removeFavoriteById(articleId: String) = withContext(Dispatchers.IO) {
        dao.deleteFavorite(articleId)
    }

    suspend fun deleteHistoryItem(articleId: String) = withContext(Dispatchers.IO) {
        dao.deleteHistoryItem(articleId)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearHistory()
    }

    companion object {
        @Volatile
        private var INSTANCE: EncyclopediaRepository? = null

        fun getInstance(context: Context): EncyclopediaRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: EncyclopediaRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
