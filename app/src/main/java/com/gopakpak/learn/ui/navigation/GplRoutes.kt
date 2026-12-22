package com.gopakpak.learn.ui.navigation

import kotlinx.serialization.Serializable

sealed interface GplRoute {
    @Serializable data object Home : GplRoute
    @Serializable data object Learn : GplRoute
    @Serializable data object GameHub : GplRoute
    @Serializable data object Profile : GplRoute

    @Serializable data class LessonDetail(val topicId: String) : GplRoute
    @Serializable data class UmpamaScreen(val dailyOnly: Boolean = false) : GplRoute
    @Serializable data object ConversationHub : GplRoute
    @Serializable data class ConversationDetail(val category: String) : GplRoute
    @Serializable data class ReadingWriting(val mode: String) : GplRoute
    @Serializable data class QuizArena(val mode: String) : GplRoute

    @Serializable data object WordQuest : GplRoute
    @Serializable data object CocokkanKata : GplRoute
    @Serializable data object SusunKalimat : GplRoute
    @Serializable data object TebakGambarBudaya : GplRoute
    @Serializable data object PuzzleGambarPakpak : GplRoute
    @Serializable data object PuzzleGambarSendiri : GplRoute
    @Serializable data object TekaTekiPakpak : GplRoute

    @Serializable data object Favorites : GplRoute
    @Serializable data object History : GplRoute
    @Serializable data object Achievements : GplRoute
    @Serializable data object CoinHistory : GplRoute
    @Serializable data object Settings : GplRoute
    @Serializable data object About : GplRoute

    @Serializable data object EncyclopediaHome : GplRoute
    @Serializable data object EncyclopediaArticlesHub : GplRoute
    @Serializable data object EncyclopediaStories : GplRoute
    @Serializable data class EncyclopediaStoryReader(
        val storyId: String,
        val resumeFromSaved: Boolean = false
    ) : GplRoute
    @Serializable data object EncyclopediaSongs : GplRoute
    @Serializable data class EncyclopediaSongReader(
        val songId: String,
        val resumeFromSaved: Boolean = false
    ) : GplRoute
    @Serializable data class EncyclopediaCategory(val categoryId: String) : GplRoute
    @Serializable data class EncyclopediaArticle(
        val articleId: String,
        val focusSectionId: String? = null,
        val resumeFromSaved: Boolean = false
    ) : GplRoute
    @Serializable data object EncyclopediaSearch : GplRoute
    @Serializable data class EncyclopediaLibrary(val initialTab: Int = 0) : GplRoute
    @Serializable data class EncyclopediaSuak(val focusSuakId: String? = null) : GplRoute
    @Serializable data class EncyclopediaMarga(val focusMargaId: String? = null) : GplRoute
    @Serializable data class EncyclopediaTimeline(val focusEventId: String? = null) : GplRoute
    @Serializable data class EncyclopediaFaq(val focusFaqId: String? = null) : GplRoute
    @Serializable data class EncyclopediaGlossary(val focusTermId: String? = null) : GplRoute
    @Serializable data class EncyclopediaOralTraditions(val focusItemId: String? = null) : GplRoute
    @Serializable data class EncyclopediaArchivesReferences(
        val initialTab: Int = 0,
        val focusId: String? = null
    ) : GplRoute
}

