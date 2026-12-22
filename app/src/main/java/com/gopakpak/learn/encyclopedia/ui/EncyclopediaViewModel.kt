package com.gopakpak.learn.encyclopedia.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gopakpak.learn.data.local.EncyclopediaBookmarkEntity
import com.gopakpak.learn.data.local.EncyclopediaFavoriteEntity
import com.gopakpak.learn.data.local.EncyclopediaHistoryEntity
import com.gopakpak.learn.data.local.EncyclopediaReadingProgressEntity
import com.gopakpak.learn.encyclopedia.data.EncyclopediaRepository
import com.gopakpak.learn.encyclopedia.data.EncyclopediaSearchEngine
import com.gopakpak.learn.encyclopedia.model.EncyclopediaArticle
import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchResult
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchScope
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSongsCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaStoriesCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSupportingContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EncyclopediaUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val manifest: EncyclopediaManifest? = null,
    val supporting: EncyclopediaSupportingContent? = null,
    val storiesCatalog: EncyclopediaStoriesCatalog? = null,
    val songsCatalog: EncyclopediaSongsCatalog? = null,
    val bookmarks: List<EncyclopediaBookmarkEntity> = emptyList(),
    val favorites: List<EncyclopediaFavoriteEntity> = emptyList(),
    val progressMap: Map<String, EncyclopediaReadingProgressEntity> = emptyMap(),
    val history: List<EncyclopediaHistoryEntity> = emptyList(),
    val searchQuery: String = "",
    val searchScope: EncyclopediaSearchScope = EncyclopediaSearchScope.ALL,
    val searchResults: List<EncyclopediaSearchResult> = emptyList()
)

class EncyclopediaViewModel(
    application: Application,
    private val repository: EncyclopediaRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repository = EncyclopediaRepository.getInstance(application)
    )

    private data class ContentState(
        val isLoading: Boolean = true,
        val errorMessage: String? = null,
        val manifest: EncyclopediaManifest? = null,
        val supporting: EncyclopediaSupportingContent? = null,
        val storiesCatalog: EncyclopediaStoriesCatalog? = null,
        val songsCatalog: EncyclopediaSongsCatalog? = null
    )

    private data class SearchFilterState(
        val query: String = "",
        val scope: EncyclopediaSearchScope = EncyclopediaSearchScope.ALL
    )

    private val contentState = MutableStateFlow(ContentState())
    private val searchState = MutableStateFlow(SearchFilterState())

    private val contentAndSearchFlow = combine(contentState, searchState) { content, search ->
        val results = if (search.query.isBlank()) {
            emptyList()
        } else {
            EncyclopediaSearchEngine.search(
                query = search.query,
                scope = search.scope,
                manifest = content.manifest,
                supporting = content.supporting,
                storiesCatalog = content.storiesCatalog,
                songsCatalog = content.songsCatalog
            )
        }
        Triple(content, search, results)
    }

    val uiState: StateFlow<EncyclopediaUiState> = combine(
        contentAndSearchFlow,
        combine(
            repository.bookmarksFlow,
            repository.favoritesFlow,
            repository.progressMapFlow,
            repository.historyFlow
        ) { bookmarks, favorites, progressMap, history ->
            Quadruple(bookmarks, favorites, progressMap, history)
        }
    ) { (content, search, results), (bookmarks, favorites, progressMap, history) ->
        EncyclopediaUiState(
            isLoading = content.isLoading,
            errorMessage = content.errorMessage,
            manifest = content.manifest,
            supporting = content.supporting,
            storiesCatalog = content.storiesCatalog,
            songsCatalog = content.songsCatalog,
            bookmarks = bookmarks,
            favorites = favorites,
            progressMap = progressMap,
            history = history,
            searchQuery = search.query,
            searchScope = search.scope,
            searchResults = results
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = EncyclopediaUiState()
    )

    init {
        reloadContent()
    }

    fun reloadContent() {
        viewModelScope.launch {
            contentState.value = contentState.value.copy(isLoading = true, errorMessage = null)
            try {
                val manifest = repository.loadManifest()
                val supporting = repository.loadSupporting()
                val storiesCatalog = repository.loadStories()
                val songsCatalog = repository.loadSongs()
                contentState.value = ContentState(
                    isLoading = false,
                    errorMessage = null,
                    manifest = manifest,
                    supporting = supporting,
                    storiesCatalog = storiesCatalog,
                    songsCatalog = songsCatalog
                )
            } catch (e: Exception) {
                contentState.value = ContentState(
                    isLoading = false,
                    errorMessage = e.message ?: "Gagal memuat konten Ensiklopedia Pakpak."
                )
            }
        }
    }

    fun setSearchQuery(query: String) {
        searchState.value = searchState.value.copy(query = query)
    }

    fun setSearchScope(scope: EncyclopediaSearchScope) {
        searchState.value = searchState.value.copy(scope = scope)
    }

    fun toggleBookmark(article: EncyclopediaArticle) {
        viewModelScope.launch {
            repository.toggleBookmark(article)
        }
    }

    fun toggleFavorite(article: EncyclopediaArticle) {
        viewModelScope.launch {
            repository.toggleFavorite(article)
        }
    }

    fun recordArticleOpened(article: EncyclopediaArticle) {
        viewModelScope.launch {
            repository.recordArticleOpened(article)
        }
    }

    fun saveReadingProgress(
        article: EncyclopediaArticle,
        lastSectionId: String,
        lastSectionTitle: String,
        scrollItemIndex: Int,
        scrollItemOffset: Int,
        progressPercent: Int
    ) {
        viewModelScope.launch {
            repository.saveReadingProgress(
                article = article,
                lastSectionId = lastSectionId,
                lastSectionTitle = lastSectionTitle,
                scrollItemIndex = scrollItemIndex,
                scrollItemOffset = scrollItemOffset,
                progressPercent = progressPercent
            )
        }
    }

    fun removeBookmarkById(articleId: String) {
        viewModelScope.launch {
            repository.removeBookmarkById(articleId)
        }
    }

    fun removeFavoriteById(articleId: String) {
        viewModelScope.launch {
            repository.removeFavoriteById(articleId)
        }
    }

    fun deleteHistoryItem(articleId: String) {
        viewModelScope.launch {
            repository.deleteHistoryItem(articleId)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
