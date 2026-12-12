package com.gopakpak.learn.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.gopakpak.learn.BuildConfig
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.ui.components.GplTopAppBar
import com.gopakpak.learn.ui.navigation.GplRoute
import com.gopakpak.learn.ui.screens.AboutScreen
import com.gopakpak.learn.ui.screens.AchievementsScreen
import com.gopakpak.learn.ui.screens.CocokkanKataScreen
import com.gopakpak.learn.ui.screens.CoinHistoryScreen
import com.gopakpak.learn.ui.screens.ConversationDetailScreen
import com.gopakpak.learn.ui.screens.ConversationHubScreen
import com.gopakpak.learn.ui.screens.FavoritesScreen
import com.gopakpak.learn.ui.screens.GameHubScreen
import com.gopakpak.learn.ui.screens.HistoryScreen
import com.gopakpak.learn.ui.screens.HomeScreen
import com.gopakpak.learn.ui.screens.LearnScreen
import com.gopakpak.learn.ui.screens.LessonDetailScreen
import com.gopakpak.learn.ui.screens.ProfileScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarScreen
import com.gopakpak.learn.ui.screens.PuzzleGambarSendiriScreen
import com.gopakpak.learn.ui.screens.QuizArenaScreen
import com.gopakpak.learn.ui.screens.ReadingWritingScreen
import com.gopakpak.learn.ui.screens.SettingsScreen
import com.gopakpak.learn.ui.screens.SusunKalimatScreen
import com.gopakpak.learn.ui.screens.TebakGambarBudayaScreen
import com.gopakpak.learn.ui.screens.TekaTekiScreen
import com.gopakpak.learn.ui.screens.UmpamaScreen
import com.gopakpak.learn.ui.screens.WordQuestScreen
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState

private data class TopLevelDestination(
    val route: GplRoute,
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val matches: (NavDestination?) -> Boolean
)

private fun NavDestination?.isTopLevel(): Boolean {
    if (this == null) return true
    return hasRoute<GplRoute.Home>() ||
        hasRoute<GplRoute.Learn>() ||
        hasRoute<GplRoute.GameHub>() ||
        hasRoute<GplRoute.Profile>()
}

private fun resolveTopBarTitles(entry: androidx.navigation.NavBackStackEntry?): Pair<String, String?> {
    val dest = entry?.destination ?: return "GO PAKPAK LEARN" to "Bahasa & Budaya Pakpak"
    return when {
        dest.hasRoute<GplRoute.Home>() -> "GO PAKPAK LEARN" to "Njuah-njuah • Belajar Pakpak"
        dest.hasRoute<GplRoute.Learn>() -> "Pusat Belajar" to "Materi, Percakapan & Evaluasi"
        dest.hasRoute<GplRoute.GameHub>() -> "Pusat Permainan" to "Belajar Sambil Bermain"
        dest.hasRoute<GplRoute.Profile>() -> "Profil Pelajar" to "Progres & Pengaturan"
        dest.hasRoute<GplRoute.LessonDetail>() -> {
            val topicId = runCatching { entry.toRoute<GplRoute.LessonDetail>().topicId }.getOrNull()
            val topicTitle = PakpakContentRepository.lessonTopics.find { it.id == topicId }?.title ?: "Detail Materi"
            topicTitle to "Materi Bahasa Pakpak"
        }
        dest.hasRoute<GplRoute.UmpamaScreen>() -> "Umpama Pakpak" to "Kearifan Leluhur"
        dest.hasRoute<GplRoute.ConversationHub>() -> "Percakapan" to "25 Dialog Kehidupan"
        dest.hasRoute<GplRoute.ConversationDetail>() -> {
            val cat = runCatching { entry.toRoute<GplRoute.ConversationDetail>().category }.getOrNull()
            (cat ?: "Dialog Pakpak") to "Percakapan Kontekstual"
        }
        dest.hasRoute<GplRoute.ReadingWriting>() -> {
            val mode = runCatching { entry.toRoute<GplRoute.ReadingWriting>().mode }.getOrNull()
            val title = when (mode) {
                "membaca" -> "Membaca Kosakata"
                "menyalin" -> "Menyalin Kata"
                "melengkapi" -> "Melengkapi Kalimat"
                "menyusun" -> "Menyusun Kalimat"
                else -> "Membaca & Menulis"
            }
            title to "Latihan Aktif"
        }
        dest.hasRoute<GplRoute.QuizArena>() -> {
            val mode = runCatching { entry.toRoute<GplRoute.QuizArena>().mode }.getOrNull()
            val title = when (mode) {
                "latihan" -> "Latihan Pemahaman"
                "tebak_pakpak" -> "Tebak Arti Pakpak"
                "tebak_indo" -> "Tebak Bahasa Pakpak"
                else -> "Kuis Pilihan Ganda"
            }
            title to "Uji Pemahaman"
        }
        dest.hasRoute<GplRoute.WordQuest>() -> "Susun Kata" to "Word Quest • 5 Dunia"
        dest.hasRoute<GplRoute.CocokkanKata>() -> "Cocokkan Kata" to "Memori & Padanan"
        dest.hasRoute<GplRoute.SusunKalimat>() -> "Susun Kalimat" to "Melengkapi Kalimat"
        dest.hasRoute<GplRoute.TebakGambarBudaya>() -> "Tebak Gambar Budaya" to "Warisan Visual Pakpak"
        dest.hasRoute<GplRoute.PuzzleGambarPakpak>() -> "Puzzle Gambar Pakpak" to "Susun Ilustrasi 3×3 – 7×7"
        dest.hasRoute<GplRoute.PuzzleGambarSendiri>() -> "Puzzle Gambar Sendiri" to "Foto Pribadi • Offline"
        dest.hasRoute<GplRoute.TekaTekiPakpak>() -> "Teka-Teki Pakpak" to "Kearifan & Logika Lokal"
        dest.hasRoute<GplRoute.Favorites>() -> "Favorit Saya" to "Koleksi Tersimpan"
        dest.hasRoute<GplRoute.History>() -> "Riwayat Belajar" to "Jejak Aktivitas"
        dest.hasRoute<GplRoute.Achievements>() -> "Prestasi & Lencana" to "Pencapaian Belajar"
        dest.hasRoute<GplRoute.CoinHistory>() -> "Riwayat Koin" to "Catatan Transaksi"
        dest.hasRoute<GplRoute.Settings>() -> "Pengaturan" to "Tema, Audio & Notifikasi"
        dest.hasRoute<GplRoute.About>() -> "Tentang Aplikasi" to "GO PAKPAK LEARN ${BuildConfig.VERSION_NAME}"
        else -> "GO PAKPAK LEARN" to null
    }
}

@Composable
fun GplAppShell(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetBgmEnabled: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onSetBgmVolume: (Float) -> Unit,
    onSetFontScalePreset: (Int) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onUpdateIdentity: (String, String) -> Unit,
    onToggleLessonCompleted: (String, String) -> Unit,
    onMarkWordLearned: (String, String) -> Unit,
    onToggleFavorite: (String, String, String, String) -> Unit,
    onLogActivity: (String, String, String, Int, Int) -> Unit,
    onMarkContentCompletedOnce: (
        contentKey: String,
        type: String,
        title: String,
        detail: String,
        xp: Int,
        coins: Int
    ) -> Unit = { _, _, _, _, _, _ -> },
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordWordQuestResult: (com.gopakpak.learn.QuestWorld, Int, Int, Int, Int, Int, Boolean) -> Unit,
    onRecordCocokkanKataResult: (Int, Int, Int, Int, Int, Boolean) -> Unit,
    onRecordSusunKalimatResult: (Int, Int, Int, Int, Int, Boolean) -> Unit,
    onUnlockBonusGame: (String, Boolean) -> Unit = { _, _ -> },
    onRecordBonusGameResult: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onRecordQuizSession: (String, Int, Int, Int) -> Unit,
    onClearHistory: () -> Unit,
    onClearCoinTransactions: () -> Unit,
    onResetGameProgress: (String) -> Unit,
    onDismissOnboarding: () -> Unit = {},
    onSaveCustomPuzzlePhoto: (com.gopakpak.learn.data.local.CustomPuzzlePhotoEntity) -> Unit = {},
    onRecordCustomPuzzleSession: suspend (
        photoId: String,
        photoTitle: String,
        mode: String,
        cols: Int,
        rows: Int,
        status: String,
        moves: Int,
        elapsedSeconds: Int,
        mistakes: Int
    ) -> Pair<Boolean, Boolean> = { _, _, _, _, _, _, _, _, _ -> false to false },
    onDeleteCustomPuzzlePhoto: (String) -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val gplColors = LocalGplColors.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val isTopLevel = currentDest.isTopLevel()
    val (barTitle, barSubtitle) = resolveTopBarTitles(navBackStackEntry)
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val topDestinations = listOf(
        TopLevelDestination(
            route = GplRoute.Home,
            label = "Beranda",
            icon = Icons.Rounded.Home,
            tag = "nav_tab_home",
            matches = { it?.hasRoute<GplRoute.Home>() == true }
        ),
        TopLevelDestination(
            route = GplRoute.Learn,
            label = "Belajar",
            icon = Icons.Rounded.AutoStories,
            tag = "nav_tab_learn",
            matches = { it?.hasRoute<GplRoute.Learn>() == true }
        ),
        TopLevelDestination(
            route = GplRoute.GameHub,
            label = "Game",
            icon = Icons.Rounded.SportsEsports,
            tag = "nav_tab_games",
            matches = { it?.hasRoute<GplRoute.GameHub>() == true }
        ),
        TopLevelDestination(
            route = GplRoute.Profile,
            label = "Profil",
            icon = Icons.Rounded.Person,
            tag = "nav_tab_profile",
            matches = { it?.hasRoute<GplRoute.Profile>() == true }
        )
    )

    fun navigateTopLevel(route: GplRoute) {
        onPlaySfx(GplSfx.TAP)
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                GplTopAppBar(
                    title = barTitle,
                    subtitle = barSubtitle,
                    canNavigateBack = !isTopLevel,
                    onBack = {
                        onPlaySfx(GplSfx.TAP)
                        if (backDispatcher != null) {
                            backDispatcher.onBackPressed()
                        } else {
                            navController.popBackStack()
                        }
                    },
                    coins = uiState.profile.coins,
                    onCoinsClick = {
                        onPlaySfx(GplSfx.TAP)
                        navController.navigate(GplRoute.CoinHistory) {
                            launchSingleTop = true
                        }
                    },
                    soundEnabled = uiState.settings.soundEnabled,
                    onToggleSound = {
                        onToggleSound(!uiState.settings.soundEnabled)
                    }
                )
            },
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(
                        containerColor = gplColors.navy,
                        contentColor = Color.White
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = dest.matches(currentDest)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = gplColors.navy,
                                    selectedTextColor = gplColors.gold,
                                    indicatorColor = gplColors.gold,
                                    unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.72f)
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevel) {
                    NavigationRail(
                        containerColor = gplColors.navy,
                        contentColor = Color.White
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = dest.matches(currentDest)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = gplColors.navy,
                                    selectedTextColor = gplColors.gold,
                                    indicatorColor = gplColors.gold,
                                    unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.72f)
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = GplRoute.Home,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<GplRoute.Home> {
                        HomeScreen(
                            uiState = uiState,
                            onOpenLearn = { navigateTopLevel(GplRoute.Learn) },
                            onOpenFirstLesson = {
                                onPlaySfx(GplSfx.TAP)
                                onDismissOnboarding()
                                navController.navigate(GplRoute.LessonDetail("kosakata"))
                            },
                            onDismissOnboarding = onDismissOnboarding,
                            onOpenConversations = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.ConversationHub)
                            },
                            onOpenGames = { navigateTopLevel(GplRoute.GameHub) },
                            onOpenQuiz = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.QuizArena("kuis"))
                            },
                            onOpenReadingWriting = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.ReadingWriting("membaca"))
                            },
                            onOpenUmpama = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.UmpamaScreen(dailyOnly = false))
                            },
                            onOpenUmpamaDaily = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.UmpamaScreen(dailyOnly = true))
                            },
                            onOpenProfile = { navigateTopLevel(GplRoute.Profile) }
                        )
                    }

                    composable<GplRoute.Learn> {
                        LearnScreen(
                            uiState = uiState,
                            onOpenTopic = { topicId ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.LessonDetail(topicId))
                            },
                            onOpenUmpama = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.UmpamaScreen(dailyOnly = false))
                            },
                            onOpenConversationCategory = { category ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.ConversationDetail(category))
                            },
                            onOpenReadingWriting = { mode ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.ReadingWriting(mode))
                            },
                            onOpenQuizMode = { mode ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.QuizArena(mode))
                            }
                        )
                    }

                    composable<GplRoute.GameHub> {
                        GameHubScreen(
                            uiState = uiState,
                            onOpenWordQuest = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.WordQuest) { launchSingleTop = true }
                            },
                            onOpenCocokkanKata = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.CocokkanKata) { launchSingleTop = true }
                            },
                            onOpenSusunKalimat = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.SusunKalimat) { launchSingleTop = true }
                            },
                            onOpenTebakGambar = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.TebakGambarBudaya) { launchSingleTop = true }
                            },
                            onOpenPuzzleGambar = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.PuzzleGambarPakpak) { launchSingleTop = true }
                            },
                            onOpenTekaTeki = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.TekaTekiPakpak) { launchSingleTop = true }
                            },
                            onUnlockBonusGame = onUnlockBonusGame,
                            onSpendCoins = onSpendCoins,
                            onOpenCustomPhotoPuzzle = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.PuzzleGambarSendiri) { launchSingleTop = true }
                            }
                        )
                    }

                    composable<GplRoute.Profile> {
                        ProfileScreen(
                            uiState = uiState,
                            onUpdateIdentity = onUpdateIdentity,
                            onOpenAchievements = { navController.navigate(GplRoute.Achievements) },
                            onOpenHistory = { navController.navigate(GplRoute.History) },
                            onOpenFavorites = { navController.navigate(GplRoute.Favorites) },
                            onOpenCoinHistory = { navController.navigate(GplRoute.CoinHistory) },
                            onOpenSettings = { navController.navigate(GplRoute.Settings) },
                            onOpenAbout = { navController.navigate(GplRoute.About) }
                        )
                    }

                    composable<GplRoute.LessonDetail> { entry ->
                        val args = entry.toRoute<GplRoute.LessonDetail>()
                        LessonDetailScreen(
                            topicId = args.topicId,
                            uiState = uiState,
                            onToggleCompleted = onToggleLessonCompleted,
                            onMarkWordLearned = { pakpak, indo ->
                                onPlaySfx(GplSfx.TAP)
                                onMarkWordLearned(pakpak, indo)
                            },
                            onToggleFavorite = onToggleFavorite
                        )
                    }

                    composable<GplRoute.UmpamaScreen> { entry ->
                        val args = entry.toRoute<GplRoute.UmpamaScreen>()
                        UmpamaScreen(
                            dailyOnlyInitial = args.dailyOnly,
                            uiState = uiState,
                            onToggleFavorite = onToggleFavorite,
                            onLogUmpamaRead = { item ->
                                onMarkContentCompletedOnce(
                                    "umpama:${item.id}",
                                    "Umpama",
                                    item.pakpak,
                                    item.artiIndonesia,
                                    10,
                                    2
                                )
                            }
                        )
                    }

                    composable<GplRoute.ConversationHub> {
                        ConversationHubScreen(
                            onOpenCategory = { category ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.ConversationDetail(category))
                            }
                        )
                    }

                    composable<GplRoute.ConversationDetail> { entry ->
                        val args = entry.toRoute<GplRoute.ConversationDetail>()
                        ConversationDetailScreen(
                            category = args.category,
                            uiState = uiState,
                            onToggleFavorite = onToggleFavorite,
                            onFinishDialogue = { cat, title ->
                                onMarkContentCompletedOnce(
                                    "chat:$cat:$title",
                                    "Percakapan",
                                    title,
                                    cat,
                                    15,
                                    3
                                )
                            }
                        )
                    }

                    composable<GplRoute.ReadingWriting> { entry ->
                        val args = entry.toRoute<GplRoute.ReadingWriting>()
                        ReadingWritingScreen(
                            mode = args.mode,
                            onPlaySfx = onPlaySfx,
                            onCompleteSession = onRecordQuizSession,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.QuizArena> { entry ->
                        val args = entry.toRoute<GplRoute.QuizArena>()
                        QuizArenaScreen(
                            mode = args.mode,
                            onPlaySfx = onPlaySfx,
                            onCompleteQuiz = onRecordQuizSession,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.WordQuest> {
                        WordQuestScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = onRecordWordQuestResult,
                            onExitToHub = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.CocokkanKata> {
                        CocokkanKataScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = onRecordCocokkanKataResult,
                            onExitToHub = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.SusunKalimat> {
                        SusunKalimatScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = onRecordSusunKalimatResult,
                            onExitToHub = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.TebakGambarBudaya> {
                        TebakGambarBudayaScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = { level, score, stars, correct, mistakes, passed ->
                                onRecordBonusGameResult(
                                    "tebak_gambar",
                                    level,
                                    3,
                                    score,
                                    stars,
                                    correct,
                                    mistakes,
                                    passed,
                                    "Game Budaya",
                                    "Tebak Gambar Budaya Lv.$level",
                                    if (passed) "Skor $score • $stars bintang" else "Latihan skor $score"
                                )
                            },
                            onExitToHub = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.PuzzleGambarPakpak> {
                        PuzzleGambarScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = { level, score, stars, correct, mistakes, passed ->
                                onRecordBonusGameResult(
                                    "puzzle_gambar",
                                    level,
                                    10,
                                    score,
                                    stars,
                                    correct,
                                    mistakes,
                                    passed,
                                    "Game Budaya",
                                    "Puzzle Gambar Tahap $level",
                                    "Skor $score • $stars bintang"
                                )
                            },
                            onExitToHub = { navController.popBackStack() },
                            onOpenCustomPhotoPuzzle = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.PuzzleGambarSendiri) { launchSingleTop = true }
                            }
                        )
                    }

                    composable<GplRoute.PuzzleGambarSendiri> {
                        PuzzleGambarSendiriScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onSavePhoto = onSaveCustomPuzzlePhoto,
                            onRecordSession = onRecordCustomPuzzleSession,
                            onDeletePhoto = onDeleteCustomPuzzlePhoto,
                            onExitToBuiltIn = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.TekaTekiPakpak> {
                        TekaTekiScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = { level, score, stars, correct, mistakes, passed ->
                                onRecordBonusGameResult(
                                    "teka_teki",
                                    level,
                                    3,
                                    score,
                                    stars,
                                    correct,
                                    mistakes,
                                    passed,
                                    "Game Logika",
                                    "Teka-Teki Pakpak Lv.$level",
                                    if (passed) "Skor $score • $stars bintang" else "Latihan skor $score"
                                )
                            },
                            onExitToHub = { navController.popBackStack() }
                        )
                    }

                    composable<GplRoute.Favorites> {
                        FavoritesScreen(
                            uiState = uiState,
                            onRemoveFavorite = onToggleFavorite
                        )
                    }

                    composable<GplRoute.History> {
                        HistoryScreen(
                            uiState = uiState,
                            onClearHistory = onClearHistory
                        )
                    }

                    composable<GplRoute.Achievements> {
                        AchievementsScreen(uiState = uiState)
                    }

                    composable<GplRoute.CoinHistory> {
                        CoinHistoryScreen(
                            uiState = uiState,
                            onClearTransactions = onClearCoinTransactions
                        )
                    }

                    composable<GplRoute.Settings> {
                        SettingsScreen(
                            uiState = uiState,
                            onSetDarkMode = onSetDarkMode,
                            onSetSoundEnabled = onToggleSound,
                            onSetBgmEnabled = onSetBgmEnabled,
                            onSetSfxVolume = onSetSfxVolume,
                            onSetBgmVolume = onSetBgmVolume,
                            onSetFontScalePreset = onSetFontScalePreset,
                            onSetRemindersEnabled = onSetRemindersEnabled,
                            onResetGameProgress = onResetGameProgress
                        )
                    }

                    composable<GplRoute.About> {
                        AboutScreen()
                    }
                }
            }
        }
    }
}
