package com.gopakpak.learn.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gopakpak.learn.QuestWorld
import com.gopakpak.learn.audio.GPLAudioManager
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.data.local.AchievementEntity
import com.gopakpak.learn.data.local.CoinTransactionEntity
import com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity
import com.gopakpak.learn.data.local.CustomPuzzleRecordEntity
import com.gopakpak.learn.data.local.CustomPuzzleSessionEntity
import com.gopakpak.learn.data.local.FavoriteEntity
import com.gopakpak.learn.data.local.GameSummaryEntity
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.data.local.HistoryEntity
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.LessonProgressEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.data.local.WordQuestLevelEntity
import com.gopakpak.learn.notifications.StudyReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class GplUiState(
    val profile: LearnerProfileEntity = LearnerProfileEntity(),
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val lessonProgress: Map<String, LessonProgressEntity> = emptyMap(),
    val favorites: List<FavoriteEntity> = emptyList(),
    val favoriteKeys: Set<String> = emptySet(),
    val history: List<HistoryEntity> = emptyList(),
    val coinTransactions: List<CoinTransactionEntity> = emptyList(),
    val wordQuestLevels: Map<String, WordQuestLevelEntity> = emptyMap(),
    val gameSummaries: Map<String, GameSummaryEntity> = emptyMap(),
    val achievements: List<AchievementEntity> = emptyList(),
    val learnedCount: Int = 0,
    val learnedWords: Set<String> = emptySet(),
    val unlockedBonusGames: Set<String> = GplRepository.ALL_BONUS_GAME_IDS,
    val completedContentKeys: Set<String> = emptySet(),
    val onboardingDismissed: Boolean = false,
    val voiceOverEnabled: Boolean = true,
    val voiceOverVolume: Float = 0.90f,
    val customPuzzlePhotos: List<CustomPuzzlePhotoEntity> = emptyList(),
    val customPuzzleRecords: List<CustomPuzzleRecordEntity> = emptyList(),
    val customPuzzleSessions: List<CustomPuzzleSessionEntity> = emptyList()
)

class GplMainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GplRepository.getInstance(application)
    val audio = GPLAudioManager.getInstance(application)

    val voiceOverCoordinator = audio.voiceOverCoordinator

    private val _umpamaCount = MutableStateFlow(0)
    val umpamaCount: StateFlow<Int> = _umpamaCount

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.ensureInitialized()
            _umpamaCount.value = PakpakContentRepository.getUmpamaList(getApplication()).size
        }
    }

    val uiState: StateFlow<GplUiState> = combine(
        repo.profileFlow,
        repo.settingsFlow.onEach { s ->
            audio.applySettings(s.soundEnabled, s.bgmEnabled, s.sfxVolume, s.bgmVolume)
        },
        repo.lessonProgressFlow,
        repo.favoritesFlow,
        repo.favoriteKeysFlow
    ) { profile, settings, lessons, favorites, favKeys ->
        GplUiState(
            profile = profile,
            settings = settings,
            lessonProgress = lessons,
            favorites = favorites,
            favoriteKeys = favKeys
        )
    }.combine(
        combine(
            repo.historyFlow,
            repo.coinTransactionsFlow,
            repo.wordQuestLevelsFlow,
            repo.gameSummariesFlow,
            repo.achievementsFlow
        ) { history, coinTx, wqLevels, summaries, achievements ->
            listOf(history, coinTx, wqLevels, summaries, achievements)
        }
    ) { base, extras ->
        @Suppress("UNCHECKED_CAST")
        base.copy(
            history = extras[0] as List<HistoryEntity>,
            coinTransactions = extras[1] as List<CoinTransactionEntity>,
            wordQuestLevels = extras[2] as Map<String, WordQuestLevelEntity>,
            gameSummaries = extras[3] as Map<String, GameSummaryEntity>,
            achievements = extras[4] as List<AchievementEntity>
        )
    }.combine(
        combine(
            repo.learnedCountFlow,
            repo.learnedWordKeysFlow,
            repo.unlockedBonusGamesFlow,
            repo.completedContentKeysFlow,
            repo.onboardingDismissedFlow
        ) { count, keys, unlockedGames, completedKeys, onboardingDismissed ->
            listOf(count, keys, unlockedGames, completedKeys, onboardingDismissed)
        }
    ) { state, extraList ->
        @Suppress("UNCHECKED_CAST")
        state.copy(
            learnedCount = extraList[0] as Int,
            learnedWords = extraList[1] as Set<String>,
            unlockedBonusGames = (extraList[2] as Set<String>) + GplRepository.ALL_BONUS_GAME_IDS,
            completedContentKeys = extraList[3] as Set<String>,
            onboardingDismissed = extraList[4] as Boolean
        )
    }.combine(
        combine(
            repo.customPuzzlePhotosFlow,
            repo.customPuzzleRecordsFlow,
            repo.customPuzzleSessionsFlow,
            repo.voiceOverEnabledFlow,
            repo.voiceOverVolumeFlow
        ) { photos, records, sessions, voEnabled, voVolume ->
            audio.applyVoiceOverSettings(voEnabled, voVolume)
            listOf(photos, records, sessions, voEnabled, voVolume)
        }
    ) { state, customData ->
        @Suppress("UNCHECKED_CAST")
        state.copy(
            customPuzzlePhotos = customData[0] as List<CustomPuzzlePhotoEntity>,
            customPuzzleRecords = customData[1] as List<CustomPuzzleRecordEntity>,
            customPuzzleSessions = customData[2] as List<CustomPuzzleSessionEntity>,
            voiceOverEnabled = customData[3] as Boolean,
            voiceOverVolume = customData[4] as Float
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GplUiState()
    )

    fun dismissOnboarding() = repo.setOnboardingDismissed(true)

    fun playSfx(sfx: GplSfx) = audio.play(sfx)

    fun setVoiceOverEnabled(enabled: Boolean) {
        repo.setVoiceOverEnabled(enabled)
        audio.applyVoiceOverSettings(enabled, uiState.value.voiceOverVolume)
    }

    fun setVoiceOverVolume(volume: Float) {
        val norm = volume.coerceIn(0f, 1f)
        repo.setVoiceOverVolume(norm)
        audio.applyVoiceOverSettings(uiState.value.voiceOverEnabled, norm)
    }

    fun updateProfileIdentity(name: String, avatar: String) {
        viewModelScope.launch {
            repo.updateProfileIdentity(name, avatar)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(darkMode = enabled) }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(soundEnabled = enabled) }
            if (enabled) {
                audio.applySettings(
                    soundEnabled = true,
                    bgmEnabled = uiState.value.settings.bgmEnabled,
                    sfxVolume = uiState.value.settings.sfxVolume,
                    bgmVolume = uiState.value.settings.bgmVolume
                )
                audio.play(GplSfx.TAP)
            }
        }
    }

    fun setBgmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(bgmEnabled = enabled) }
        }
    }

    fun setSfxVolume(volume: Float) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(sfxVolume = volume.coerceIn(0f, 1f)) }
        }
    }

    fun setBgmVolume(volume: Float) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(bgmVolume = volume.coerceIn(0f, 1f)) }
        }
    }

    fun setFontScalePreset(preset: Int) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(fontScalePreset = preset.coerceIn(0, 2)) }
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(remindersEnabled = enabled) }
            StudyReminderScheduler.setDailyReminderEnabled(getApplication(), enabled)
        }
    }

    fun toggleLessonCompleted(lessonId: String, title: String) {
        viewModelScope.launch(NonCancellable) {
            repo.toggleLessonCompleted(lessonId, title)
            audio.play(GplSfx.CORRECT)
        }
    }

    fun markWordLearned(pakpak: String, indonesia: String) {
        viewModelScope.launch(NonCancellable) {
            repo.markWordLearned(pakpak, indonesia)
        }
    }

    fun toggleFavorite(key: String, type: String, title: String, subtitle: String) {
        viewModelScope.launch(NonCancellable) {
            repo.toggleFavorite(key, type, title, subtitle)
            audio.play(GplSfx.TAP)
        }
    }

    fun logActivity(type: String, title: String, detail: String = "", xp: Int = 0, coins: Int = 0) {
        viewModelScope.launch(NonCancellable) {
            repo.logActivity(type, title, detail, xp, coins)
        }
    }

    fun markContentCompletedOnce(
        contentKey: String,
        type: String,
        title: String,
        detail: String,
        xp: Int,
        coins: Int
    ) {
        viewModelScope.launch(NonCancellable) {
            val awarded = repo.markContentCompletedOnce(contentKey, type, title, detail, xp, coins)
            audio.play(if (awarded) GplSfx.CORRECT else GplSfx.TAP)
        }
    }

    fun earnCoins(amount: Int, description: String) {
        viewModelScope.launch(NonCancellable) {
            repo.earnCoins(amount, description)
            audio.play(GplSfx.COIN)
        }
    }

    suspend fun trySpendCoins(amount: Int, description: String): Boolean {
        val ok = repo.spendCoins(amount, description)
        if (ok) audio.play(GplSfx.COIN)
        return ok
    }

    fun recordWordQuestResult(
        world: QuestWorld,
        level: Int,
        stars: Int,
        score: Int,
        correctCount: Int,
        mistakes: Int,
        passed: Boolean
    ) {
        val sessionKey = "wq_${world.id}_${level}_${UUID.randomUUID()}"
        viewModelScope.launch(NonCancellable) {
            repo.recordWordQuestResult(
                world = world,
                level = level,
                stars = stars,
                score = score,
                correctCount = correctCount,
                mistakes = mistakes,
                passed = passed,
                sessionKey = sessionKey
            )
        }
    }

    fun recordCocokkanKataResult(
        level: Int,
        score: Int,
        stars: Int,
        matchedPairs: Int,
        mistakes: Int,
        passed: Boolean
    ) {
        val sessionKey = "ck_${level}_${UUID.randomUUID()}"
        viewModelScope.launch(NonCancellable) {
            repo.recordCocokkanKataResult(
                level = level,
                score = score,
                stars = stars,
                matchedPairs = matchedPairs,
                mistakes = mistakes,
                passed = passed,
                sessionKey = sessionKey
            )
        }
    }

    fun recordSusunKalimatResult(
        level: Int,
        score: Int,
        stars: Int,
        correctCount: Int,
        mistakes: Int,
        passed: Boolean
    ) {
        val sessionKey = "sk_${level}_${UUID.randomUUID()}"
        viewModelScope.launch(NonCancellable) {
            repo.recordSusunKalimatResult(
                level = level,
                score = score,
                stars = stars,
                correctCount = correctCount,
                mistakes = mistakes,
                passed = passed,
                sessionKey = sessionKey
            )
        }
    }

    fun recordBonusGameResult(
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
        val sessionKey = "${gameId}_${level}_${UUID.randomUUID()}"
        viewModelScope.launch(NonCancellable) {
            repo.recordBonusGameResult(
                gameId = gameId,
                level = level,
                maxLevel = maxLevel,
                score = score,
                stars = stars,
                correctCount = correctCount,
                mistakes = mistakes,
                passed = passed,
                historyType = historyType,
                historyTitle = historyTitle,
                detail = detail,
                sessionKey = sessionKey
            )
        }
    }

    fun recordQuizSession(modeTitle: String, score: Int, total: Int, correct: Int) {
        val sessionKey = "quiz_${UUID.randomUUID()}"
        viewModelScope.launch(NonCancellable) {
            repo.recordQuizSession(
                modeTitle = modeTitle,
                score = score,
                totalQuestions = total,
                correctAnswers = correct,
                sessionKey = sessionKey
            )
        }
    }

    fun clearLearningHistory() {
        viewModelScope.launch(NonCancellable) {
            repo.clearLearningHistory()
        }
    }

    fun clearCoinTransactions() {
        viewModelScope.launch(NonCancellable) {
            repo.clearCoinTransactions()
        }
    }

    fun resetGameProgress(gameId: String) {
        viewModelScope.launch(NonCancellable) {
            repo.resetGameProgress(gameId)
        }
    }

    fun saveCustomPuzzlePhoto(photo: CustomPuzzlePhotoEntity) {
        viewModelScope.launch(NonCancellable) {
            repo.saveCustomPuzzlePhoto(photo)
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
    ): Pair<Boolean, Boolean> {
        val sessionKey = "cp_${photoId}_${status}_${UUID.randomUUID()}"
        return kotlinx.coroutines.withContext(NonCancellable) {
            repo.recordCustomPuzzleSession(
                photoId = photoId,
                photoTitle = photoTitle,
                mode = mode,
                cols = cols,
                rows = rows,
                status = status,
                moves = moves,
                elapsedSeconds = elapsedSeconds,
                mistakes = mistakes,
                sessionKey = sessionKey
            )
        }
    }

    fun deleteCustomPuzzlePhoto(photoId: String) {
        viewModelScope.launch(NonCancellable) {
            repo.deleteCustomPuzzlePhoto(photoId)
        }
    }
}
