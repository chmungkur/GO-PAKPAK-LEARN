package com.gopakpak.learn.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gopakpak.learn.BuildConfig
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.audio.GplVoiceOverCoordinator
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchTarget
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSongsCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaStoriesCatalog
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaArchivesReferencesScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaArticleReaderScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaArticlesHubScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaCategoryScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaFaqScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaGlossaryScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaHomeScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaLibraryScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaMargaScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaOralTraditionsScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaSearchScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaSongReaderScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaSongsListScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaStoriesListScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaStoryReaderScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaSuakScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaTimelineScreen
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaViewModel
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

private fun resolveTopBarTitles(
    entry: androidx.navigation.NavBackStackEntry?,
    encyclopediaManifest: EncyclopediaManifest? = null,
    storiesCatalog: EncyclopediaStoriesCatalog? = null,
    songsCatalog: EncyclopediaSongsCatalog? = null
): Pair<String, String?> {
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
        dest.hasRoute<GplRoute.EncyclopediaHome>() -> "Ensiklopedia Pakpak" to "Artikel, Cerita, Lagu & FAQ"
        dest.hasRoute<GplRoute.EncyclopediaArticlesHub>() -> "Artikel Pakpak" to "Literasi & Pengetahuan Tematik"
        dest.hasRoute<GplRoute.EncyclopediaStories>() -> "Cerita Pakpak" to "Legenda, Folklor & Tradisi Tutur"
        dest.hasRoute<GplRoute.EncyclopediaStoryReader>() -> {
            val storyId = runCatching { entry.toRoute<GplRoute.EncyclopediaStoryReader>().storyId }.getOrNull()
            val story = storiesCatalog?.stories?.find { it.id == storyId }
            (story?.title ?: "Cerita Pakpak") to (story?.classification ?: "Cerita Rakyat")
        }
        dest.hasRoute<GplRoute.EncyclopediaSongs>() -> "Makna Lagu Pakpak" to "Latar, Makna & Nilai Budaya Lagu"
        dest.hasRoute<GplRoute.EncyclopediaSongReader>() -> {
            val songId = runCatching { entry.toRoute<GplRoute.EncyclopediaSongReader>().songId }.getOrNull()
            val song = songsCatalog?.songs?.find { it.id == songId }
            (song?.title ?: "Makna Lagu Pakpak") to (song?.category ?: "Lagu Pakpak")
        }
        dest.hasRoute<GplRoute.EncyclopediaCategory>() -> {
            val catId = runCatching { entry.toRoute<GplRoute.EncyclopediaCategory>().categoryId }.getOrNull()
            val cat = encyclopediaManifest?.categories?.find { it.id == catId }
            (cat?.name ?: "Kategori Ensiklopedia") to "Ensiklopedia Pakpak"
        }
        dest.hasRoute<GplRoute.EncyclopediaArticle>() -> {
            val artId = runCatching { entry.toRoute<GplRoute.EncyclopediaArticle>().articleId }.getOrNull()
            val art = encyclopediaManifest?.articles?.find { it.id == artId }
            (art?.title ?: "Artikel Ensiklopedia") to (art?.categoryName ?: "Ensiklopedia Pakpak")
        }
        dest.hasRoute<GplRoute.EncyclopediaSearch>() -> "Cari Ensiklopedia" to "Pencarian Lintas Konten Offline"
        dest.hasRoute<GplRoute.EncyclopediaLibrary>() -> "Koleksi & Jejak Baca" to "Bookmark, Favorit & Riwayat"
        dest.hasRoute<GplRoute.EncyclopediaSuak>() -> "Lima Suak Pakpak" to "Simsim, Keppas, Pegagan, Boang, Kelasen"
        dest.hasRoute<GplRoute.EncyclopediaMarga>() -> "Dokumentasi Marga" to "Catatan Kekerabatan & Persebaran"
        dest.hasRoute<GplRoute.EncyclopediaTimeline>() -> "Timeline Sejarah Pakpak" to "Kronologi & Sumber Sejarah"
        dest.hasRoute<GplRoute.EncyclopediaFaq>() -> "FAQ Budaya Pakpak" to "Pertanyaan yang Sering Diajukan"
        dest.hasRoute<GplRoute.EncyclopediaGlossary>() -> "Glosarium Pakpak" to "Istilah Adat, Budaya & Bahasa"
        dest.hasRoute<GplRoute.EncyclopediaOralTraditions>() -> "Cerita & Tradisi Lisan" to "Legenda, Folklor & Petuah"
        dest.hasRoute<GplRoute.EncyclopediaArchivesReferences>() -> "Arsip & Pusat Referensi" to "Dokumen Sejarah & Pustaka Resmi"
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
    navController: NavHostController = rememberNavController(),
    encyclopediaViewModel: EncyclopediaViewModel? = null,
    voiceOverCoordinator: GplVoiceOverCoordinator? = null,
    onSetVoiceOverEnabled: (Boolean) -> Unit = {},
    onSetVoiceOverVolume: (Float) -> Unit = {},
    onDarkBottomBarChanged: (Boolean) -> Unit = {}
) {
    val gplColors = LocalGplColors.current
    val resolvedEncVm = encyclopediaViewModel ?: viewModel()
    val encyclopediaState by resolvedEncVm.uiState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val isTopLevel = currentDest.isTopLevel()
    val (barTitle, barSubtitle) = resolveTopBarTitles(
        entry = navBackStackEntry,
        encyclopediaManifest = encyclopediaState.manifest,
        storiesCatalog = encyclopediaState.storiesCatalog,
        songsCatalog = encyclopediaState.songsCatalog
    )
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val isGameRoute = currentDest?.let { dest ->
        dest.hasRoute<GplRoute.WordQuest>() ||
            dest.hasRoute<GplRoute.CocokkanKata>() ||
            dest.hasRoute<GplRoute.SusunKalimat>() ||
            dest.hasRoute<GplRoute.TebakGambarBudaya>() ||
            dest.hasRoute<GplRoute.PuzzleGambarPakpak>() ||
            dest.hasRoute<GplRoute.PuzzleGambarSendiri>() ||
            dest.hasRoute<GplRoute.TekaTekiPakpak>()
    } == true

    LaunchedEffect(isGameRoute, voiceOverCoordinator) {
        if (!isGameRoute) {
            voiceOverCoordinator?.exitAllArenas()
        }
    }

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
        val hasDarkBottomBar = !useRail && isTopLevel
        LaunchedEffect(hasDarkBottomBar, onDarkBottomBarChanged) {
            onDarkBottomBarChanged(hasDarkBottomBar)
        }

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
                        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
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
                            onOpenProfile = { navigateTopLevel(GplRoute.Profile) },
                            onOpenEncyclopedia = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaHome) { launchSingleTop = true }
                            }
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
                            onExitToHub = { navController.popBackStack() },
                            voiceOver = voiceOverCoordinator
                        )
                    }

                    composable<GplRoute.CocokkanKata> {
                        CocokkanKataScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = onRecordCocokkanKataResult,
                            onExitToHub = { navController.popBackStack() },
                            voiceOver = voiceOverCoordinator
                        )
                    }

                    composable<GplRoute.SusunKalimat> {
                        SusunKalimatScreen(
                            uiState = uiState,
                            onPlaySfx = onPlaySfx,
                            onEarnCoins = onEarnCoins,
                            onSpendCoins = onSpendCoins,
                            onRecordResult = onRecordSusunKalimatResult,
                            onExitToHub = { navController.popBackStack() },
                            voiceOver = voiceOverCoordinator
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
                            onExitToHub = { navController.popBackStack() },
                            voiceOver = voiceOverCoordinator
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
                            },
                            voiceOver = voiceOverCoordinator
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
                            onExitToBuiltIn = { navController.popBackStack() },
                            voiceOver = voiceOverCoordinator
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
                            onExitToHub = { navController.popBackStack() },
                            voiceOver = voiceOverCoordinator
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
                            onResetGameProgress = onResetGameProgress,
                            onSetVoiceOverEnabled = onSetVoiceOverEnabled,
                            onSetVoiceOverVolume = onSetVoiceOverVolume
                        )
                    }

                    composable<GplRoute.About> {
                        AboutScreen()
                    }

                    composable<GplRoute.EncyclopediaHome> {
                        EncyclopediaHomeScreen(
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onOpenSearch = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaSearch) { launchSingleTop = true }
                            },
                            onOpenArticlesHub = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaArticlesHub) { launchSingleTop = true }
                            },
                            onOpenStories = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaStories) { launchSingleTop = true }
                            },
                            onOpenStory = { storyId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaStoryReader(
                                        storyId = storyId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            },
                            onOpenSongs = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaSongs) { launchSingleTop = true }
                            },
                            onOpenSong = { songId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaSongReader(
                                        songId = songId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            },
                            onOpenCategory = { catId ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaCategory(catId))
                            },
                            onOpenArticle = { articleId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaArticle(
                                        articleId = articleId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            },
                            onOpenLibraryTab = { tabIndex ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaLibrary(tabIndex))
                            },
                            onOpenSuak = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaSuak())
                            },
                            onOpenMarga = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaMarga())
                            },
                            onOpenTimeline = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaTimeline())
                            },
                            onOpenFaq = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaFaq())
                            },
                            onOpenGlossary = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaGlossary())
                            },
                            onOpenOralTraditions = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaOralTraditions())
                            },
                            onOpenArchivesReferences = {
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaArchivesReferences())
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaArticlesHub> {
                        EncyclopediaArticlesHubScreen(
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onOpenArticle = { articleId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaArticle(
                                        articleId = articleId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaStories> {
                        EncyclopediaStoriesListScreen(
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onOpenStory = { storyId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaStoryReader(
                                        storyId = storyId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaStoryReader> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaStoryReader>()
                        EncyclopediaStoryReaderScreen(
                            storyId = args.storyId,
                            resumeFromSaved = args.resumeFromSaved,
                            uiState = encyclopediaState,
                            fontScalePreset = uiState.settings.fontScalePreset,
                            onSetFontScalePreset = onSetFontScalePreset,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onToggleBookmark = { rec ->
                                onPlaySfx(GplSfx.TAP)
                                resolvedEncVm.toggleBookmark(rec)
                            },
                            onToggleFavorite = { rec ->
                                onPlaySfx(GplSfx.TAP)
                                resolvedEncVm.toggleFavorite(rec)
                            },
                            onRecordOpened = resolvedEncVm::recordArticleOpened,
                            onSaveReadingProgress = resolvedEncVm::saveReadingProgress
                        )
                    }

                    composable<GplRoute.EncyclopediaSongs> {
                        EncyclopediaSongsListScreen(
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onOpenSong = { songId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaSongReader(
                                        songId = songId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaSongReader> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaSongReader>()
                        EncyclopediaSongReaderScreen(
                            songId = args.songId,
                            resumeFromSaved = args.resumeFromSaved,
                            uiState = encyclopediaState,
                            fontScalePreset = uiState.settings.fontScalePreset,
                            onSetFontScalePreset = onSetFontScalePreset,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onToggleBookmark = { rec ->
                                onPlaySfx(GplSfx.TAP)
                                resolvedEncVm.toggleBookmark(rec)
                            },
                            onToggleFavorite = { rec ->
                                onPlaySfx(GplSfx.TAP)
                                resolvedEncVm.toggleFavorite(rec)
                            },
                            onRecordOpened = resolvedEncVm::recordArticleOpened,
                            onSaveReadingProgress = resolvedEncVm::saveReadingProgress
                        )
                    }

                    composable<GplRoute.EncyclopediaCategory> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaCategory>()
                        EncyclopediaCategoryScreen(
                            categoryId = args.categoryId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onOpenArticle = { articleId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(
                                    GplRoute.EncyclopediaArticle(
                                        articleId = articleId,
                                        resumeFromSaved = resumeSaved
                                    )
                                )
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaArticle> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaArticle>()
                        EncyclopediaArticleReaderScreen(
                            articleId = args.articleId,
                            focusSectionId = args.focusSectionId,
                            resumeFromSaved = args.resumeFromSaved,
                            uiState = encyclopediaState,
                            fontScalePreset = uiState.settings.fontScalePreset,
                            onSetFontScalePreset = onSetFontScalePreset,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onToggleBookmark = { art ->
                                onPlaySfx(GplSfx.TAP)
                                resolvedEncVm.toggleBookmark(art)
                            },
                            onToggleFavorite = { art ->
                                onPlaySfx(GplSfx.TAP)
                                resolvedEncVm.toggleFavorite(art)
                            },
                            onArticleOpened = resolvedEncVm::recordArticleOpened,
                            onSaveReadingProgress = resolvedEncVm::saveReadingProgress
                        )
                    }

                    composable<GplRoute.EncyclopediaSearch> {
                        EncyclopediaSearchScreen(
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onQueryChange = resolvedEncVm::setSearchQuery,
                            onScopeChange = resolvedEncVm::setSearchScope,
                            onSelectResult = { target ->
                                onPlaySfx(GplSfx.TAP)
                                when (target) {
                                    is EncyclopediaSearchTarget.Article ->
                                        navController.navigate(GplRoute.EncyclopediaArticle(target.articleId))
                                    is EncyclopediaSearchTarget.Story ->
                                        navController.navigate(GplRoute.EncyclopediaStoryReader(target.storyId))
                                    is EncyclopediaSearchTarget.Song ->
                                        navController.navigate(GplRoute.EncyclopediaSongReader(target.songId))
                                    is EncyclopediaSearchTarget.Faq ->
                                        navController.navigate(GplRoute.EncyclopediaFaq(focusFaqId = target.faqId))
                                    is EncyclopediaSearchTarget.Glossary ->
                                        navController.navigate(GplRoute.EncyclopediaGlossary(focusTermId = target.termId))
                                    is EncyclopediaSearchTarget.OralTradition ->
                                        navController.navigate(GplRoute.EncyclopediaOralTraditions(focusItemId = target.itemId))
                                    is EncyclopediaSearchTarget.Timeline ->
                                        navController.navigate(GplRoute.EncyclopediaTimeline(focusEventId = target.eventId))
                                    is EncyclopediaSearchTarget.Marga ->
                                        navController.navigate(GplRoute.EncyclopediaMarga(focusMargaId = target.margaId))
                                    is EncyclopediaSearchTarget.Suak ->
                                        navController.navigate(GplRoute.EncyclopediaSuak(focusSuakId = target.suakId))
                                    is EncyclopediaSearchTarget.Archive ->
                                        navController.navigate(
                                            GplRoute.EncyclopediaArchivesReferences(
                                                initialTab = 0,
                                                focusId = target.archiveId
                                            )
                                        )
                                    is EncyclopediaSearchTarget.Reference ->
                                        navController.navigate(
                                            GplRoute.EncyclopediaArchivesReferences(
                                                initialTab = 1,
                                                focusId = target.refId
                                            )
                                        )
                                }
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaLibrary> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaLibrary>()
                        EncyclopediaLibraryScreen(
                            initialTab = args.initialTab,
                            uiState = encyclopediaState,
                            onOpenArticle = { itemId, resumeSaved ->
                                onPlaySfx(GplSfx.TAP)
                                when {
                                    itemId.startsWith("STORY-") -> navController.navigate(
                                        GplRoute.EncyclopediaStoryReader(
                                            storyId = itemId,
                                            resumeFromSaved = resumeSaved
                                        )
                                    )
                                    itemId.startsWith("SONG-") -> navController.navigate(
                                        GplRoute.EncyclopediaSongReader(
                                            songId = itemId,
                                            resumeFromSaved = resumeSaved
                                        )
                                    )
                                    else -> navController.navigate(
                                        GplRoute.EncyclopediaArticle(
                                            articleId = itemId,
                                            resumeFromSaved = resumeSaved
                                        )
                                    )
                                }
                            },
                            onRemoveBookmark = resolvedEncVm::removeBookmarkById,
                            onRemoveFavorite = resolvedEncVm::removeFavoriteById,
                            onDeleteHistoryItem = resolvedEncVm::deleteHistoryItem,
                            onClearHistory = resolvedEncVm::clearHistory
                        )
                    }

                    composable<GplRoute.EncyclopediaSuak> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaSuak>()
                        EncyclopediaSuakScreen(
                            focusSuakId = args.focusSuakId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent
                        )
                    }

                    composable<GplRoute.EncyclopediaMarga> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaMarga>()
                        EncyclopediaMargaScreen(
                            focusMargaId = args.focusMargaId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent
                        )
                    }

                    composable<GplRoute.EncyclopediaTimeline> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaTimeline>()
                        EncyclopediaTimelineScreen(
                            focusEventId = args.focusEventId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent
                        )
                    }

                    composable<GplRoute.EncyclopediaFaq> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaFaq>()
                        EncyclopediaFaqScreen(
                            focusFaqId = args.focusFaqId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent,
                            onOpenArticle = { artId ->
                                onPlaySfx(GplSfx.TAP)
                                navController.navigate(GplRoute.EncyclopediaArticle(artId))
                            }
                        )
                    }

                    composable<GplRoute.EncyclopediaGlossary> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaGlossary>()
                        EncyclopediaGlossaryScreen(
                            focusTermId = args.focusTermId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent
                        )
                    }

                    composable<GplRoute.EncyclopediaOralTraditions> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaOralTraditions>()
                        EncyclopediaOralTraditionsScreen(
                            focusItemId = args.focusItemId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent
                        )
                    }

                    composable<GplRoute.EncyclopediaArchivesReferences> { entry ->
                        val args = entry.toRoute<GplRoute.EncyclopediaArchivesReferences>()
                        EncyclopediaArchivesReferencesScreen(
                            initialTab = args.initialTab,
                            focusId = args.focusId,
                            uiState = encyclopediaState,
                            onRetryLoad = resolvedEncVm::reloadContent
                        )
                    }
                }
            }
        }
    }
}
