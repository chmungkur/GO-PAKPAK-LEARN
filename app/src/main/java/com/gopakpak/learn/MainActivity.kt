package com.gopakpak.learn

import android.content.ComponentCallbacks2
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplMainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GplMainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> viewModel.audio.onForegroundChanged(
                        foreground = true,
                        fromConfigChange = isChangingConfigurations
                    )
                    Lifecycle.Event.ON_STOP -> viewModel.audio.onForegroundChanged(
                        foreground = false,
                        fromConfigChange = isChangingConfigurations
                    )
                    else -> Unit
                }
            }
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var hasDarkBottomBar by remember { mutableStateOf(true) }

            LaunchedEffect(uiState.settings.darkMode, hasDarkBottomBar) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (uiState.settings.darkMode || hasDarkBottomBar) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            GplAppTheme(
                darkTheme = uiState.settings.darkMode,
                fontScalePreset = uiState.settings.fontScalePreset
            ) {
                GplAppShell(
                    uiState = uiState,
                    onPlaySfx = viewModel::playSfx,
                    onToggleSound = viewModel::setSoundEnabled,
                    onSetDarkMode = viewModel::setDarkMode,
                    onSetBgmEnabled = viewModel::setBgmEnabled,
                    onSetSfxVolume = viewModel::setSfxVolume,
                    onSetBgmVolume = viewModel::setBgmVolume,
                    onSetFontScalePreset = viewModel::setFontScalePreset,
                    onSetRemindersEnabled = viewModel::setRemindersEnabled,
                    onUpdateIdentity = viewModel::updateProfileIdentity,
                    onToggleLessonCompleted = viewModel::toggleLessonCompleted,
                    onMarkWordLearned = viewModel::markWordLearned,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onLogActivity = viewModel::logActivity,
                    onMarkContentCompletedOnce = viewModel::markContentCompletedOnce,
                    onEarnCoins = viewModel::earnCoins,
                    onSpendCoins = viewModel::trySpendCoins,
                    onRecordWordQuestResult = viewModel::recordWordQuestResult,
                    onRecordCocokkanKataResult = viewModel::recordCocokkanKataResult,
                    onRecordSusunKalimatResult = viewModel::recordSusunKalimatResult,
                    onRecordBonusGameResult = viewModel::recordBonusGameResult,
                    onRecordQuizSession = viewModel::recordQuizSession,
                    onClearHistory = viewModel::clearLearningHistory,
                    onClearCoinTransactions = viewModel::clearCoinTransactions,
                    onResetGameProgress = viewModel::resetGameProgress,
                    onDismissOnboarding = viewModel::dismissOnboarding,
                    onSaveCustomPuzzlePhoto = viewModel::saveCustomPuzzlePhoto,
                    onRecordCustomPuzzleSession = viewModel::recordCustomPuzzleSession,
                    onDeleteCustomPuzzlePhoto = viewModel::deleteCustomPuzzlePhoto,
                    voiceOverCoordinator = viewModel.voiceOverCoordinator,
                    onSetVoiceOverEnabled = viewModel::setVoiceOverEnabled,
                    onSetVoiceOverVolume = viewModel::setVoiceOverVolume,
                    onDarkBottomBarChanged = remember { { hasDarkBottomBar = it } }
                )
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            PuzzleThumbnailCache.clear()
        }
    }
}
