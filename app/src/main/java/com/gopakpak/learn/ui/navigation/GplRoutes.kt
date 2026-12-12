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
}
