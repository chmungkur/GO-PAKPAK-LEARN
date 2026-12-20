package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.PakpakWordQuestEngine
import com.gopakpak.learn.PakpakWordQuestProgress
import com.gopakpak.learn.QuestMasterChoiceQuestion
import com.gopakpak.learn.QuestRound
import com.gopakpak.learn.QuestWorld
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.audio.GplVoiceClip
import com.gopakpak.learn.audio.GplVoiceOverCoordinator
import com.gopakpak.learn.audio.VoiceOverRequestItem
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplAnimatedScoreComboPill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplConfettiBurstOverlay
import com.gopakpak.learn.ui.components.GplExitRoundConfirmDialog
import com.gopakpak.learn.ui.components.GplRewardBannerPill
import com.gopakpak.learn.ui.components.GplShakeContainer
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.components.GplStatBadgeCard
import com.gopakpak.learn.ui.components.MutableLongBookmark
import com.gopakpak.learn.ui.components.intListSaver
import com.gopakpak.learn.ui.components.intSetSaver
import com.gopakpak.learn.ui.components.longBookmarkSaver
import com.gopakpak.learn.ui.components.rememberIsForeground
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class WordQuestViewMode {
    MAP,
    LEVELS,
    ARENA,
    STATS,
    ACHIEVEMENTS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordQuestScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (
        world: QuestWorld,
        level: Int,
        stars: Int,
        score: Int,
        correctCount: Int,
        mistakes: Int,
        passed: Boolean
    ) -> Unit,
    onExitToHub: () -> Unit,
    voiceOver: GplVoiceOverCoordinator? = null
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current

    var mode by rememberSaveable(
        stateSaver = Saver(
            save = { it.name },
            restore = { runCatching { WordQuestViewMode.valueOf(it) }.getOrDefault(WordQuestViewMode.MAP) }
        )
    ) { mutableStateOf(WordQuestViewMode.MAP) }
    var selectedWorld by rememberSaveable(
        stateSaver = Saver(
            save = { it.name },
            restore = { runCatching { QuestWorld.valueOf(it) }.getOrDefault(QuestWorld.INTRODUCTION) }
        )
    ) { mutableStateOf(QuestWorld.INTRODUCTION) }
    var selectedLevel by rememberSaveable { mutableIntStateOf(1) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = mode != WordQuestViewMode.MAP) {
        when (mode) {
            WordQuestViewMode.ARENA -> mode = WordQuestViewMode.LEVELS
            WordQuestViewMode.LEVELS,
            WordQuestViewMode.STATS,
            WordQuestViewMode.ACHIEVEMENTS -> mode = WordQuestViewMode.MAP
            WordQuestViewMode.MAP -> Unit
        }
    }

    LaunchedEffect(mode, voiceOver) {
        if (mode != WordQuestViewMode.ARENA) {
            voiceOver?.exitAllArenas()
        }
    }

    fun isWorldUnlocked(world: QuestWorld): Boolean {
        if (world == QuestWorld.INTRODUCTION) return true
        val prev = QuestWorld.entries[world.id - 2]
        val roomDone = uiState.wordQuestLevels["w${prev.id}_l${prev.levelCount}"]?.completed == true
        return roomDone || PakpakWordQuestProgress.isWorldUnlocked(context, world)
    }

    fun isLevelUnlocked(world: QuestWorld, level: Int): Boolean {
        if (!isWorldUnlocked(world)) return false
        if (level == 1) return true
        val roomPrev = uiState.wordQuestLevels["w${world.id}_l${level - 1}"]?.completed == true
        return roomPrev || PakpakWordQuestProgress.isLevelUnlocked(context, world, level)
    }

    val mapSummary = remember(uiState.wordQuestLevels) {
        val unlockedFlags = mutableListOf<Boolean>()
        val completedCounts = mutableListOf<Int>()
        val starsList = mutableListOf<Int>()
        var sumCompleted = 0
        var sumStars = 0
        for (w in QuestWorld.entries) {
            unlockedFlags.add(isWorldUnlocked(w))
            var wCompleted = 0
            var wStars = 0
            for (lv in 1..w.levelCount) {
                val roomEntry = uiState.wordQuestLevels["w${w.id}_l$lv"]
                val isDone = roomEntry?.completed == true ||
                    PakpakWordQuestProgress.isLevelCompleted(context, w, lv)
                if (isDone) wCompleted++
                wStars += roomEntry?.bestStars
                    ?: PakpakWordQuestProgress.getLevelProgress(context, w, lv).bestStars
            }
            completedCounts.add(wCompleted)
            starsList.add(wStars)
            sumCompleted += wCompleted
            sumStars += wStars
        }
        WordQuestMapSummary(
            totalCompleted = sumCompleted,
            totalStars = maxOf(sumStars, PakpakWordQuestProgress.totalStars(context)),
            worldUnlockedFlags = unlockedFlags,
            worldCompletedCounts = completedCounts,
            worldStarsList = starsList
        )
    }
    val totalCompleted = mapSummary.totalCompleted
    val totalStars = mapSummary.totalStars
    val worldUnlockedFlags = mapSummary.worldUnlockedFlags
    val worldCompletedCounts = mapSummary.worldCompletedCounts
    val worldStarsList = mapSummary.worldStarsList

    Column(modifier = Modifier.fillMaxSize()) {
        if (mode != WordQuestViewMode.ARENA) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gplColors.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                FilterChip(
                    selected = mode == WordQuestViewMode.MAP || mode == WordQuestViewMode.LEVELS,
                    onClick = { mode = WordQuestViewMode.MAP },
                    label = { Text("Peta Dunia") },
                    modifier = Modifier.testTag("wq_tab_map")
                )
                FilterChip(
                    selected = mode == WordQuestViewMode.STATS,
                    onClick = { mode = WordQuestViewMode.STATS },
                    label = { Text("Statistik") },
                    modifier = Modifier.testTag("wq_tab_stats")
                )
                FilterChip(
                    selected = mode == WordQuestViewMode.ACHIEVEMENTS,
                    onClick = { mode = WordQuestViewMode.ACHIEVEMENTS },
                    label = { Text("Prestasi") },
                    modifier = Modifier.testTag("wq_tab_achievements")
                )
            }
        }

        AnimatedContent(targetState = mode, label = "wq_mode") { currentMode ->
            when (currentMode) {
                WordQuestViewMode.MAP -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text(
                                            text = "🗺️ Peta Petualangan Pakpak",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "$totalCompleted/50 Level Selesai • ⭐ $totalStars/150 Bintang",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.gold
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        WorldTrailCanvas(
                                            unlockedFlags = worldUnlockedFlags,
                                            completedCounts = worldCompletedCounts,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                        )
                                    }
                                }
                            }
                        }

                        items(QuestWorld.entries, key = { it.id }) { world ->
                            val worldIdx = world.id - 1
                            val unlocked = worldUnlockedFlags.getOrElse(worldIdx) { isWorldUnlocked(world) }
                            val worldCompleted = worldCompletedCounts.getOrElse(worldIdx) { 0 }
                            val worldStars = worldStarsList.getOrElse(worldIdx) { 0 }
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (unlocked) gplColors.surface else gplColors.surfaceAlt
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (unlocked) gplColors.gold.copy(alpha = 0.55f) else gplColors.border
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            if (unlocked) {
                                                onPlaySfx(GplSfx.TAP)
                                                selectedWorld = world
                                                mode = WordQuestViewMode.LEVELS
                                            } else {
                                                statusNotice = "Selesaikan Level 10 di dunia sebelumnya untuk membuka ${world.title}."
                                            }
                                        }
                                        .testTag("wq_world_${world.id}")
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Dunia ${world.id}: ${world.title}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = gplColors.textPrimary
                                            )
                                            if (!unlocked) {
                                                Icon(
                                                    Icons.Rounded.Lock,
                                                    contentDescription = "Terkunci",
                                                    tint = gplColors.textSecondary
                                                )
                                            } else {
                                                Text(
                                                    text = "⭐ $worldStars/30",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = gplColors.brandAccent
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = world.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gplColors.textSecondary
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        GplAnimatedProgressBar(
                                            progress = worldCompleted.toFloat() / world.levelCount.toFloat(),
                                            height = 7.dp
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (unlocked) "$worldCompleted/${world.levelCount} Level" else "Terkunci",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                    }
                }

                WordQuestViewMode.LEVELS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            GplCenteredContainer {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Dunia ${selectedWorld.id}: ${selectedWorld.title}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = gplColors.textPrimary
                                        )
                                        Text(
                                            text = selectedWorld.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                    OutlinedButton(onClick = { mode = WordQuestViewMode.MAP }) {
                                        Text("Peta")
                                    }
                                }
                            }
                        }

                        item {
                            GplCenteredContainer {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    (1..selectedWorld.levelCount).forEach { level ->
                                        val unlocked = isLevelUnlocked(selectedWorld, level)
                                        val roomItem = uiState.wordQuestLevels["w${selectedWorld.id}_l$level"]
                                        val legacyItem = PakpakWordQuestProgress.getLevelProgress(context, selectedWorld, level)
                                        val stars = roomItem?.bestStars ?: legacyItem.bestStars
                                        val completed = (roomItem?.completed == true) || legacyItem.completed

                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (unlocked) gplColors.surface else gplColors.surfaceAlt
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    completed -> gplColors.success
                                                    unlocked -> gplColors.gold
                                                    else -> gplColors.border
                                                }
                                            ),
                                            modifier = Modifier
                                                .width(102.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable(enabled = unlocked) {
                                                    onPlaySfx(GplSfx.TAP)
                                                    selectedLevel = level
                                                    mode = WordQuestViewMode.ARENA
                                                }
                                                .testTag("wq_level_$level")
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp)
                                            ) {
                                                Text(
                                                    text = "Lv.$level",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = gplColors.textPrimary
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                if (!unlocked) {
                                                    Icon(
                                                        Icons.Rounded.Lock,
                                                        contentDescription = "Level terkunci",
                                                        tint = gplColors.textSecondary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                } else {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        repeat(3) { s ->
                                                            Icon(
                                                                Icons.Rounded.Star,
                                                                contentDescription = null,
                                                                tint = if (s < stars) gplColors.gold else gplColors.border,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                WordQuestViewMode.STATS -> {
                    val summary = uiState.gameSummaries["wordquest"]
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            GplCenteredContainer {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    GplStatBadgeCard("🗺️", "Level", "$totalCompleted/50", modifier = Modifier.weight(1f))
                                    GplStatBadgeCard("⭐", "Bintang", "$totalStars/150", modifier = Modifier.weight(1f))
                                    GplStatBadgeCard("🏆", "Skor Terbaik", (summary?.bestScore ?: 0).toString(), modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            GplCenteredContainer {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                    border = BorderStroke(1.dp, gplColors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Ringkasan Sesi Susun Kata",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = gplColors.textPrimary
                                        )
                                        Text(
                                            text = "Total Sesi Dimainkan: ${summary?.gamesPlayed ?: 0}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textSecondary
                                        )
                                        Text(
                                            text = "Jawaban Benar: ${summary?.totalCorrect ?: 0}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textSecondary
                                        )
                                        Text(
                                            text = "Kesalahan: ${summary?.totalMistakes ?: 0}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                WordQuestViewMode.ACHIEVEMENTS -> {
                    AchievementsScreen(uiState = uiState)
                }

                WordQuestViewMode.ARENA -> {
                    WordQuestArena(
                        world = selectedWorld,
                        level = selectedLevel,
                        prevBestScore = uiState.gameSummaries["wordquest"]?.bestScore ?: 0,
                        onPlaySfx = onPlaySfx,
                        onEarnCoins = onEarnCoins,
                        onSpendCoins = onSpendCoins,
                        onStatusNotice = { statusNotice = it },
                        onComplete = { stars, score, correctCount, mistakes, passed ->
                            onRecordResult(selectedWorld, selectedLevel, stars, score, correctCount, mistakes, passed)
                        },
                        onNextLevel = {
                            if (selectedLevel < selectedWorld.levelCount) {
                                selectedLevel++
                            } else {
                                val nextWorldIndex = selectedWorld.id
                                if (nextWorldIndex < QuestWorld.entries.size) {
                                    selectedWorld = QuestWorld.entries[nextWorldIndex]
                                    selectedLevel = 1
                                } else {
                                    mode = WordQuestViewMode.MAP
                                }
                            }
                        },
                        onBackToLevels = { mode = WordQuestViewMode.LEVELS },
                        voiceOver = voiceOver
                    )
                }
            }
        }
    }

    statusNotice?.let { msg ->
        LaunchedEffect(msg) {
            delay(2500)
            statusNotice = null
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gplColors.toastContainer,
                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun WorldTrailCanvas(
    unlockedFlags: List<Boolean>,
    completedCounts: List<Int>,
    modifier: Modifier = Modifier
) {
    val gplColors = LocalGplColors.current
    Canvas(modifier = modifier) {
        val count = unlockedFlags.size.coerceAtLeast(2)
        val stepX = size.width / (count + 1)
        val points = List(count) { i ->
            val x = stepX * (i + 1)
            val y = if (i % 2 == 0) size.height * 0.34f else size.height * 0.68f
            Offset(x, y)
        }
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val p0 = points[i - 1]
                val p1 = points[i]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.25f),
            style = Stroke(
                width = 5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
        )
        points.forEachIndexed { idx, center ->
            val unlocked = unlockedFlags.getOrElse(idx) { false }
            val completed = completedCounts.getOrElse(idx) { 0 } >= 10
            val nodeColor = when {
                completed -> gplColors.success
                unlocked -> gplColors.gold
                else -> Color.White.copy(alpha = 0.28f)
            }
            drawCircle(color = nodeColor, radius = 18f, center = center)
            drawCircle(color = gplColors.navy, radius = 8f, center = center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordQuestArena(
    world: QuestWorld,
    level: Int,
    prevBestScore: Int,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onStatusNotice: (String) -> Unit,
    onComplete: (stars: Int, score: Int, correctCount: Int, mistakes: Int, passed: Boolean) -> Unit,
    onNextLevel: () -> Unit,
    onBackToLevels: () -> Unit,
    voiceOver: GplVoiceOverCoordinator? = null
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var replaySeed by rememberSaveable(world.id, level) { mutableIntStateOf(kotlin.random.Random.nextInt()) }
    val arenaKey = "wq:${world.id}:$level:$replaySeed"
    val initialBestScore = remember(arenaKey) { prevBestScore }

    val isMasterChoice = world == QuestWorld.WORD_MASTER
    val isAsyncWorld = isMasterChoice || world == QuestWorld.PAKPAK_CULTURE
    val syncTileRounds: List<QuestRound> = remember(world, level, replaySeed) {
        if (!isAsyncWorld) {
            runCatching {
                if (level == 10) {
                    PakpakWordQuestEngine.createWorldMasterSession(
                        world = world,
                        roundCount = 5,
                        random = kotlin.random.Random(replaySeed + 200)
                    )
                } else {
                    PakpakWordQuestEngine.createWorldLevelSession(
                        context = context,
                        level = level.coerceIn(1, 9),
                        world = world,
                        roundCount = 5,
                        random = kotlin.random.Random(replaySeed + 300)
                    )
                }
            }.getOrElse {
                PakpakWordQuestEngine.createWorldLevelSession(
                    context = context,
                    level = level.coerceIn(1, 9),
                    world = world,
                    roundCount = 5,
                    random = kotlin.random.Random(replaySeed + 300)
                )
            }
        } else {
            emptyList()
        }
    }
    var asyncMasterQuestions by remember(world, level, replaySeed) {
        mutableStateOf<List<QuestMasterChoiceQuestion>?>(null)
    }
    var asyncTileRounds by remember(world, level, replaySeed) {
        mutableStateOf<List<QuestRound>?>(null)
    }
    LaunchedEffect(world, level, replaySeed) {
        if (isMasterChoice) {
            asyncMasterQuestions = withContext(Dispatchers.Default) {
                runCatching {
                    PakpakWordQuestEngine.createMasterChoiceSession(
                        context, level, roundCount = 5,
                        random = kotlin.random.Random(replaySeed + 100)
                    )
                }.getOrDefault(emptyList())
            }
        } else if (world == QuestWorld.PAKPAK_CULTURE) {
            asyncTileRounds = withContext(Dispatchers.Default) {
                runCatching {
                    if (level == 10) {
                        PakpakWordQuestEngine.createCultureMasterSession(
                            context = context,
                            roundCount = 5,
                            random = kotlin.random.Random(replaySeed + 300)
                        )
                    } else {
                        PakpakWordQuestEngine.createWorldLevelSession(
                            context = context,
                            level = level.coerceIn(1, 9),
                            world = world,
                            roundCount = 5,
                            random = kotlin.random.Random(replaySeed + 300)
                        )
                    }
                }.getOrDefault(emptyList())
            }
        }
    }
    val isSessionLoading = (isMasterChoice && asyncMasterQuestions == null) ||
        (world == QuestWorld.PAKPAK_CULTURE && asyncTileRounds == null)
    val masterQuestions: List<QuestMasterChoiceQuestion> =
        if (isMasterChoice) asyncMasterQuestions.orEmpty() else emptyList()
    val tileRounds: List<QuestRound> =
        if (isMasterChoice) emptyList()
        else if (world == QuestWorld.PAKPAK_CULTURE) asyncTileRounds.orEmpty()
        else syncTileRounds

    val totalRounds = if (isMasterChoice) masterQuestions.size else tileRounds.size
    var roundIndex by rememberSaveable(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var score by rememberSaveable(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var correctCount by rememberSaveable(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var mistakes by rememberSaveable(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var combo by rememberSaveable(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var finished by rememberSaveable(world.id, level, replaySeed) { mutableStateOf(false) }
    var resultRecorded by rememberSaveable(world.id, level, replaySeed) { mutableStateOf(false) }

    var selectedTileIds by rememberSaveable(world.id, level, replaySeed, roundIndex, stateSaver = intListSaver()) {
        mutableStateOf(listOf<Int>())
    }
    val currentAnswerText = tileRounds.getOrNull(roundIndex)?.answerText.orEmpty()
    val automaticHintCount = when (currentAnswerText.count { it.isLetter() }) {
        in 4..6 -> 1
        in 7..8 -> 2
        in 9..10 -> 3
        in 11..Int.MAX_VALUE -> 4
        else -> 0
    }
    var hintedAnswerIndices by rememberSaveable(world.id, level, replaySeed, roundIndex, stateSaver = intSetSaver()) {
        mutableStateOf(
            if (currentAnswerText.isEmpty() || automaticHintCount <= 0) {
                emptySet()
            } else {
                val firstLetter = currentAnswerText.indexOfFirst { char -> char.isLetter() }
                currentAnswerText.indices
                    .filter { currentAnswerText[it].isLetter() && it != firstLetter }
                    .shuffled(kotlin.random.Random(replaySeed + roundIndex * 31))
                    .take(automaticHintCount)
                    .toSet()
            }
        )
    }
    LaunchedEffect(currentAnswerText, roundIndex, replaySeed) {
        if (currentAnswerText.isNotEmpty() && hintedAnswerIndices.isEmpty() && automaticHintCount > 0) {
            val firstLetter = currentAnswerText.indexOfFirst { char -> char.isLetter() }
            hintedAnswerIndices = currentAnswerText.indices
                .filter { currentAnswerText[it].isLetter() && it != firstLetter }
                .shuffled(kotlin.random.Random(replaySeed + roundIndex * 31))
                .take(automaticHintCount)
                .toSet()
        }
    }
    var chosenMasterOption by rememberSaveable(world.id, level, replaySeed, roundIndex) { mutableStateOf<String?>(null) }
    var roundFeedback by rememberSaveable(world.id, level, replaySeed, roundIndex) { mutableStateOf<String?>(null) }
    var freeHintUsed by rememberSaveable(world.id, level, replaySeed) { mutableStateOf(false) }
    var hintUsedThisRound by rememberSaveable(world.id, level, replaySeed, roundIndex) { mutableStateOf(false) }
    var hintMessage by rememberSaveable(world.id, level, replaySeed, roundIndex) { mutableStateOf<String?>(null) }
    val hintGuard = remember(world.id, level, replaySeed, roundIndex) { CoinActionTransactionGuard() }
    val hintInFlight by hintGuard.isInFlight.collectAsState()
    val isForeground = rememberIsForeground()
    val masterRemainingBookmark = rememberSaveable(world.id, level, replaySeed, roundIndex, saver = longBookmarkSaver()) {
        MutableLongBookmark(12_000L)
    }
    var masterTimeLeft by rememberSaveable(world.id, level, replaySeed, roundIndex) {
        mutableIntStateOf(12)
    }
    var masterLives by rememberSaveable(world.id, level, replaySeed) { mutableIntStateOf(3) }
    var confettiTrigger by remember(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var shakeTrigger by remember(world.id, level, replaySeed) { mutableIntStateOf(0) }
    var showExitConfirm by rememberSaveable(world.id, level, replaySeed) { mutableStateOf(false) }
    var timeLowAnnounced by rememberSaveable(world.id, level, replaySeed, roundIndex) { mutableStateOf(false) }

    DisposableEffect(arenaKey, voiceOver) {
        voiceOver?.enterArena(arenaKey, finished)
        onDispose { voiceOver?.suspendArena(arenaKey) }
    }
    LaunchedEffect(arenaKey, finished, voiceOver) {
        voiceOver?.updateArenaFinished(arenaKey, finished)
    }
    LaunchedEffect(arenaKey, isSessionLoading, totalRounds, finished, voiceOver) {
        if (!isSessionLoading && totalRounds > 0 && !finished) {
            voiceOver?.trigger(
                arenaKey = arenaKey,
                clip = if (isMasterChoice) GplVoiceClip.WQ_START_MASTER else GplVoiceClip.WQ_START_TILES,
                dedupKey = "start"
            )
        }
    }

    val hasActiveProgress = !finished && totalRounds > 0 && (
        roundIndex > 0 ||
            correctCount > 0 ||
            mistakes > 0 ||
            selectedTileIds.isNotEmpty() ||
            chosenMasterOption != null ||
            hintUsedThisRound ||
            freeHintUsed
    )
    fun requestExitToLevels() {
        if (hasActiveProgress) {
            showExitConfirm = true
        } else {
            voiceOver?.exitArena(arenaKey)
            onBackToLevels()
        }
    }

    BackHandler(enabled = true) {
        if (showExitConfirm) {
            showExitConfirm = false
        } else {
            requestExitToLevels()
        }
    }

    LaunchedEffect(isMasterChoice, roundIndex, replaySeed, chosenMasterOption, finished, isForeground, totalRounds, showExitConfirm) {
        if (isMasterChoice && !finished && totalRounds > 0 && chosenMasterOption == null && isForeground && !showExitConfirm) {
            val stepMs = 200L
            while (masterRemainingBookmark.value > 0L && chosenMasterOption == null) {
                delay(stepMs)
                if (chosenMasterOption == null) {
                    val rem = (masterRemainingBookmark.value - stepMs).coerceAtLeast(0L)
                    masterRemainingBookmark.value = rem
                    val sec = if (rem <= 0L) 0 else ((rem + 999L) / 1000L).toInt().coerceIn(0, 12)
                    if (sec != masterTimeLeft) {
                        masterTimeLeft = sec
                    }
                    if (sec in 1..4 && !timeLowAnnounced) {
                        timeLowAnnounced = true
                        voiceOver?.trigger(
                            arenaKey = arenaKey,
                            clip = GplVoiceClip.WQ_TIME_LOW,
                            dedupKey = "wq_time_low_r$roundIndex"
                        )
                    }
                }
            }
            if (masterRemainingBookmark.value <= 0L && chosenMasterOption == null && roundIndex < masterQuestions.size) {
                val timedOutQ = masterQuestions[roundIndex]
                chosenMasterOption = "__TIMEOUT__"
                combo = 0
                mistakes++
                shakeTrigger++
                val nextLives = (masterLives - 1).coerceAtLeast(0)
                masterLives = nextLives
                onPlaySfx(GplSfx.WRONG)
                if (nextLives <= 0) {
                    voiceOver?.trigger(arenaKey, GplVoiceClip.WQ_LIVES_EMPTY, dedupKey = "wq_lives_empty")
                } else {
                    voiceOver?.trigger(arenaKey, GplVoiceClip.WQ_TIMEOUT, dedupKey = "wq_timeout_r$roundIndex")
                }
                roundFeedback = "Waktu habis! Jawaban benar: ${timedOutQ.answerText}"
            }
        }
    }

    LaunchedEffect(finished, world.id, level, replaySeed) {
        if (finished && totalRounds > 0 && !resultRecorded) {
            resultRecorded = true
            val rawStars = when {
                correctCount >= totalRounds && mistakes <= 1 -> 3
                correctCount >= 4 -> 2
                correctCount >= 3 -> 1
                else -> 0
            }
            val passed = rawStars >= 1 && (!isMasterChoice || masterLives > 0)
            val stars = if (passed) rawStars else 0
            if (passed) confettiTrigger++
            onPlaySfx(if (passed) GplSfx.LEVEL_WIN else GplSfx.WRONG)
            onComplete(stars, score, correctCount, mistakes, passed)
            val isNewRecord = passed && initialBestScore > 0 && score > initialBestScore
            val seq = buildList {
                add(VoiceOverRequestItem(if (passed) GplVoiceClip.COMMON_LEVEL_COMPLETE else GplVoiceClip.COMMON_LEVEL_FAILED, "result_status"))
                GplVoiceClip.starClip(stars)?.let { add(VoiceOverRequestItem(it, "result_stars")) }
                add(VoiceOverRequestItem(GplVoiceClip.COMMON_REWARD_EARNED, "result_reward"))
                if (isNewRecord) add(VoiceOverRequestItem(GplVoiceClip.COMMON_NEW_RECORD, "result_record"))
            }
            voiceOver?.enqueueSequence(arenaKey, seq)
        }
    }

    val arenaListState = rememberLazyListState()

    LaunchedEffect(world.id, level, replaySeed, roundIndex, finished) {
        arenaListState.scrollToItem(0)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = arenaListState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("wq_arena_list")
        ) {
        item {
            GplCenteredContainer {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${world.title} • Level $level",
                        style = MaterialTheme.typography.titleMedium,
                        color = gplColors.textPrimary
                    )
                    OutlinedButton(
                        onClick = { requestExitToLevels() },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Daftar Level")
                    }
                }
            }
        }

        if (isSessionLoading) {
            item {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.dp, gplColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            CircularProgressIndicator(color = gplColors.gold, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Menyiapkan soal ${world.title}...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = gplColors.textSecondary
                            )
                        }
                    }
                }
            }
        } else if (totalRounds == 0) {
            item {
                GplCenteredContainer {
                    WordQuestEmptyErrorCard(
                        worldTitle = world.title,
                        level = level,
                        onBackToLevels = onBackToLevels,
                        onRetry = { replaySeed = kotlin.random.Random.nextInt() }
                    )
                }
            }
        } else if (finished) {
            val rawStars = when {
                correctCount >= totalRounds && mistakes <= 1 -> 3
                correctCount >= 4 -> 2
                correctCount >= 3 -> 1
                else -> 0
            }
            val passed = rawStars >= 1 && (!isMasterChoice || masterLives > 0)
            val stars = if (passed) rawStars else 0
            val xpReward = if (passed) 40 + stars * 15 else 15
            val coinReward = if (passed) 10 + stars * 5 else 3
            item {
                GplCenteredContainer {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                        border = BorderStroke(1.2.dp, gplColors.gold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text(if (passed) "🎉" else "💪", style = MaterialTheme.typography.displaySmall)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    isMasterChoice && masterLives <= 0 -> "Nyawa Habis!"
                                    passed -> "Level $level Berhasil!"
                                    else -> "Belum Tuntas"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = gplColors.textPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            GplStarRatingRow(stars = stars, starSize = 32.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Skor: $score • Benar: $correctCount/$totalRounds",
                                style = MaterialTheme.typography.titleMedium,
                                color = gplColors.brandAccent
                            )
                            Spacer(Modifier.height(8.dp))
                            GplRewardBannerPill(xp = xpReward, coins = coinReward)
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { replaySeed = kotlin.random.Random.nextInt() },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ulangi")
                                }
                                if (passed) {
                                    Button(
                                        onClick = onNextLevel,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("Level Berikutnya")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GplCenteredContainer {
                    GplShakeContainer(shakeKey = shakeTrigger) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                            border = BorderStroke(1.2.dp, gplColors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Ronde ${roundIndex + 1}/$totalRounds",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = gplColors.brandAccent
                                    )
                                    GplAnimatedScoreComboPill(score = score, combo = combo)
                                }
                                Spacer(Modifier.height(8.dp))
                                GplAnimatedProgressBar(progress = (roundIndex + 1f) / totalRounds.toFloat())
                                Spacer(Modifier.height(16.dp))

                            if (isMasterChoice) {
                                val q = masterQuestions[roundIndex]
                                MasterChoiceTimerSection(
                                    masterLives = masterLives,
                                    timeLeftProvider = { masterTimeLeft }
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (q.direction.name.startsWith("PAKPAK")) {
                                        "APA ARTI KATA PAKPAK INI?"
                                    } else {
                                        "APA BAHASA PAKPAK DARI?"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.textSecondary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = q.promptText,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = gplColors.textPrimary
                                )
                                Spacer(Modifier.height(14.dp))
                                q.options.forEachIndexed { optIdx, opt ->
                                    val locked = chosenMasterOption != null
                                    val isRight = opt.equals(q.answerText, ignoreCase = true)
                                    val isSelected = opt == chosenMasterOption
                                    val bg = when {
                                        !locked -> gplColors.surfaceAlt
                                        isRight -> gplColors.success.copy(alpha = 0.18f)
                                        isSelected -> gplColors.error.copy(alpha = 0.18f)
                                        else -> gplColors.surfaceAlt
                                    }
                                    val border = when {
                                        !locked -> gplColors.border
                                        isRight -> gplColors.success
                                        isSelected -> gplColors.error
                                        else -> gplColors.border
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = bg,
                                        border = BorderStroke(1.2.dp, border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !locked) {
                                                chosenMasterOption = opt
                                                if (isRight) {
                                                    combo++
                                                    correctCount++
                                                    val speedBonus = masterTimeLeft * 5
                                                    score += 100 + combo * 20 + speedBonus
                                                    onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                    voiceOver?.trigger(
                                                        arenaKey = arenaKey,
                                                        clip = if (combo >= 3) GplVoiceClip.COMMON_PRAISE_COMBO else GplVoiceClip.correctVariant(roundIndex + score)
                                                    )
                                                    roundFeedback = "Benar! +$speedBonus bonus cepat • ${q.word.pakpak} = ${q.word.indonesia}"
                                                } else {
                                                    combo = 0
                                                    mistakes++
                                                    shakeTrigger++
                                                    val nextLives = (masterLives - 1).coerceAtLeast(0)
                                                    masterLives = nextLives
                                                    onPlaySfx(GplSfx.WRONG)
                                                    if (nextLives <= 0) {
                                                        voiceOver?.trigger(arenaKey, GplVoiceClip.WQ_LIVES_EMPTY, dedupKey = "wq_lives_empty")
                                                    } else {
                                                        voiceOver?.trigger(arenaKey, GplVoiceClip.wrongVariant(roundIndex + mistakes))
                                                    }
                                                    roundFeedback = "Kurang tepat. Jawaban: ${q.answerText}"
                                                }
                                            }
                                            .testTag("wq_master_opt_$optIdx")
                                    ) {
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = gplColors.textPrimary,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            } else {
                                val round = tileRounds[roundIndex]
                                Text(
                                    text = round.questionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.textSecondary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = round.promptText,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = gplColors.textPrimary
                                )
                                Spacer(Modifier.height(14.dp))

                                val tileMap = remember(round.tiles) { round.tiles.associateBy { it.id } }
                                val selectedTiles = selectedTileIds.mapNotNull { tileMap[it] }
                                val hintedTileIds = remember(round.tiles, hintedAnswerIndices) {
                                    round.tiles.filter { it.answerIndex in hintedAnswerIndices }
                                        .map { it.id }.toSet()
                                }
                                val builtAnswer = PakpakWordQuestEngine.buildAnswerWithHints(
                                    round.answerText,
                                    round.tiles,
                                    selectedTileIds,
                                    hintedAnswerIndices
                                )
                                val answerLetterPositions = remember(round.answerText) {
                                    round.answerText.indices.filter { round.answerText[it].isLetter() }
                                }
                                val wordParts = remember(round.answerText) {
                                    round.answerText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = gplColors.surfaceAlt,
                                    border = BorderStroke(1.2.dp, gplColors.gold.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        var cursor = 0
                                        var selectedCursor = 0
                                        val slotSize = if (LocalDensity.current.fontScale >= 1.12f) 42.dp else 34.dp
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            wordParts.forEach { part ->
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    part.forEach { answerCharacter ->
                                                        if (answerCharacter == '-') {
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = gplColors.tileContainer,
                                                                border = BorderStroke(1.dp, gplColors.gold),
                                                                modifier = Modifier.size(slotSize)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = "-",
                                                                        style = MaterialTheme.typography.titleSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = gplColors.onTileContainer
                                                                    )
                                                                }
                                                            }
                                                        } else {
                                                            val slotIndex = cursor
                                                            val answerPosition = answerLetterPositions.getOrNull(cursor++)
                                                            val locked = answerPosition in hintedAnswerIndices
                                                            val tileAtSlot = if (locked) {
                                                                round.tiles.firstOrNull {
                                                                    it.answerIndex == answerPosition
                                                                }
                                                            } else {
                                                                selectedTiles.getOrNull(selectedCursor++)
                                                            }
                                                            val filled = tileAtSlot != null
                                                            val removableTileId = if (!locked && roundFeedback == null) tileAtSlot?.id else null
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = if (filled) gplColors.tileContainer else gplColors.surface,
                                                                border = BorderStroke(
                                                                    1.dp,
                                                                    if (filled) gplColors.gold else gplColors.border
                                                                ),
                                                                modifier = Modifier
                                                                    .size(slotSize)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .clickable(enabled = removableTileId != null) {
                                                                        removableTileId?.let { id ->
                                                                            onPlaySfx(GplSfx.TAP)
                                                                            selectedTileIds = selectedTileIds - id
                                                                        }
                                                                    }
                                                                    .testTag("wq_slot_$slotIndex")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = tileAtSlot?.letter?.uppercaseChar()?.toString() ?: "",
                                                                        style = MaterialTheme.typography.titleSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = if (filled) gplColors.onTileContainer else gplColors.textSecondary
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (selectedTiles.isEmpty() && hintedTileIds.isEmpty()) {
                                                "Ketuk huruf di bawah untuk mengisi ${round.tiles.size} kotak"
                                            } else {
                                                "${selectedTiles.size + hintedTileIds.size}/${round.tiles.size} huruf terisi"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gplColors.textSecondary
                                        )
                                    }
                                }

                                hintMessage?.let { hint ->
                                    Spacer(Modifier.height(8.dp))
                                    Text(hint, style = MaterialTheme.typography.bodySmall, color = gplColors.brandAccent)
                                }

                                Spacer(Modifier.height(14.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    round.tiles.forEachIndexed { tileIdx, tile ->
                                        val lockedHint = tile.id in hintedTileIds
                                        val used = tile.id in selectedTileIds || lockedHint
                                        val tileScale by animateFloatAsState(
                                            targetValue = if (used) 0.92f else 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                            label = "wq_tile_scale_${tile.id}"
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (used) gplColors.surfaceAlt else gplColors.tileContainer,
                                            border = BorderStroke(1.dp, if (used) gplColors.border else gplColors.gold),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .scale(tileScale)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(enabled = roundFeedback == null && !lockedHint) {
                                                    onPlaySfx(GplSfx.TAP)
                                                    selectedTileIds = if (used) {
                                                        selectedTileIds - tile.id
                                                    } else {
                                                        selectedTileIds + tile.id
                                                    }
                                                }
                                                .testTag("wq_tile_$tileIdx")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = tile.letter.uppercaseChar().toString(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (used) gplColors.textSecondary else gplColors.onTileContainer
                                                )
                                            }
                                        }
                                    }
                                }

                                if (roundFeedback == null) {
                                    Spacer(Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                if (selectedTileIds.isNotEmpty()) {
                                                    selectedTileIds = selectedTileIds.dropLast(1)
                                                    onPlaySfx(GplSfx.TAP)
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Hapus satu huruf", modifier = Modifier.size(18.dp))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (selectedTileIds.isNotEmpty()) {
                                                    selectedTileIds = emptyList()
                                                    onPlaySfx(GplSfx.TAP)
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ClearAll, contentDescription = "Bersihkan semua huruf", modifier = Modifier.size(18.dp))
                                        }
                                        OutlinedButton(
                                            enabled = !hintUsedThisRound && roundFeedback == null && !hintInFlight,
                                            onClick = {
                                                if (hintUsedThisRound || roundFeedback != null || hintInFlight) return@OutlinedButton
                                                val snapWorldId = world.id
                                                val snapLevel = level
                                                val snapSeed = replaySeed
                                                val snapRoundIdx = roundIndex
                                                val snapAnswerText = round.answerText
                                                val cost = if (!freeHintUsed) 0 else 15
                                                hintGuard.launchExclusive(
                                                    scope = scope,
                                                    onFailure = {
                                                        hintMessage = "Transaksi koin gagal diproses."
                                                    }
                                                ) {
                                                    val ok = cost == 0 || onSpendCoins(cost, "Petunjuk Susun Kata")
                                                    if (!ok) {
                                                        hintMessage = "Koin belum cukup (butuh 15 koin)."
                                                        voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                        return@launchExclusive
                                                    }
                                                    val stillValid = !finished &&
                                                        roundFeedback == null &&
                                                        !hintUsedThisRound &&
                                                        world.id == snapWorldId &&
                                                        level == snapLevel &&
                                                        replaySeed == snapSeed &&
                                                        roundIndex == snapRoundIdx
                                                    if (!stillValid) {
                                                        if (cost > 0) {
                                                            onEarnCoins(cost, "Pengembalian Petunjuk Susun Kata")
                                                            onStatusNotice("Ronde berubah saat memproses petunjuk. Koin dikembalikan.")
                                                        }
                                                        return@launchExclusive
                                                    }
                                                    freeHintUsed = true
                                                    hintUsedThisRound = true
                                                    voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_HINT_USED, dedupKey = "wq_hint_r$snapRoundIdx")
                                                    val expected = snapAnswerText.uppercase()
                                                    val firstChar = expected.firstOrNull() ?: '?'
                                                    hintMessage = "Petunjuk: Diawali huruf '$firstChar' (${expected.length} karakter)."
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1.7f)
                                                .height(48.dp)
                                                .testTag("wq_hint_btn")
                                        ) {
                                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                when {
                                                    hintUsedThisRound -> "Petunjuk Aktif"
                                                    !freeHintUsed -> "Gratis"
                                                    else -> "Hint (15)"
                                                }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            val ok = PakpakWordQuestEngine.isCorrect(round.answerText, builtAnswer)
                                            if (ok) {
                                                combo++
                                                correctCount++
                                                score += 100 + combo * 20
                                                onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                voiceOver?.trigger(
                                                    arenaKey = arenaKey,
                                                    clip = if (combo >= 3) GplVoiceClip.COMMON_PRAISE_COMBO else GplVoiceClip.correctVariant(roundIndex + score)
                                                )
                                                roundFeedback = "Tepat! ${round.word.pakpak} = ${round.word.indonesia}"
                                            } else {
                                                combo = 0
                                                mistakes++
                                                shakeTrigger++
                                                onPlaySfx(GplSfx.WRONG)
                                                voiceOver?.trigger(arenaKey, GplVoiceClip.wrongVariant(roundIndex + mistakes))
                                                roundFeedback = "Belum tepat. Jawaban benar: ${round.answerText}"
                                            }
                                        },
                                        enabled = selectedTileIds.isNotEmpty() || (round.tiles.isNotEmpty() && hintedTileIds.size >= round.tiles.size),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wq_check_btn")
                                    ) {
                                        Text("Periksa Jawaban")
                                    }
                                }
                            }

                            roundFeedback?.let { fb ->
                                val feedbackRequester = remember { BringIntoViewRequester() }
                                LaunchedEffect(roundIndex, fb) {
                                    delay(80)
                                    feedbackRequester.bringIntoView()
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(feedbackRequester)
                                ) {
                                    Spacer(Modifier.height(14.dp))
                                    val isSuccess = fb.startsWith("Benar") || fb.startsWith("Tepat")
                                    val color = if (isSuccess) gplColors.success else gplColors.error
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = color.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth().testTag("wq_feedback_banner")
                                    ) {
                                        Text(fb, style = MaterialTheme.typography.bodyMedium, color = color, modifier = Modifier.padding(12.dp))
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    val outOfLives = isMasterChoice && masterLives <= 0
                                    Button(
                                        onClick = {
                                            if (outOfLives || roundIndex + 1 >= totalRounds) {
                                                finished = true
                                            } else {
                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_NEXT_CHALLENGE)
                                                roundIndex++
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("wq_next_btn")
                                    ) {
                                        Text(
                                            if (outOfLives || roundIndex + 1 >= totalRounds) {
                                                "Lihat Hasil"
                                            } else {
                                                "Ronde Berikutnya"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }

        }
        }

        GplConfettiBurstOverlay(triggerKey = confettiTrigger)

        if (showExitConfirm) {
            GplExitRoundConfirmDialog(
                title = "Keluar dari Level $level?",
                message = "Kamu sudah memulai ronde ${roundIndex + 1}/$totalRounds. Jika keluar sekarang, progres level ini akan direset.",
                onConfirmLeave = {
                    showExitConfirm = false
                    voiceOver?.exitArena(arenaKey)
                    onBackToLevels()
                },
                onDismissStay = { showExitConfirm = false }
            )
        }
    }
}

@Composable
internal fun WordQuestEmptyErrorCard(
    worldTitle: String,
    level: Int,
    onBackToLevels: () -> Unit,
    onRetry: () -> Unit
) {
    val gplColors = LocalGplColors.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = gplColors.surface),
        border = BorderStroke(1.2.dp, gplColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wq_empty_error_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text("⚠️", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Soal Tidak Tersedia",
                style = MaterialTheme.typography.headlineSmall,
                color = gplColors.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Data soal $worldTitle Level $level belum dapat dimuat. Silakan muat ulang atau kembali ke daftar level.",
                style = MaterialTheme.typography.bodyMedium,
                color = gplColors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBackToLevels,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Daftar Level")
                }
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gplColors.actionContainer,
                        contentColor = gplColors.onActionContainer
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Muat Ulang")
                }
            }
        }
    }
}

private data class WordQuestMapSummary(
    val totalCompleted: Int,
    val totalStars: Int,
    val worldUnlockedFlags: List<Boolean>,
    val worldCompletedCounts: List<Int>,
    val worldStarsList: List<Int>
)

@Composable
private fun MasterChoiceTimerSection(
    masterLives: Int,
    timeLeftProvider: () -> Int
) {
    val gplColors = LocalGplColors.current
    val timeLeft = timeLeftProvider()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "❤️".repeat(masterLives) + "🤍".repeat((3 - masterLives).coerceAtLeast(0)),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics {
                    contentDescription = "Sisa $masterLives dari 3 nyawa"
                }
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (timeLeft <= 4) gplColors.error.copy(alpha = 0.16f) else gplColors.goldSoft
            ) {
                Text(
                    text = "⏱️ $timeLeft dtk",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (timeLeft <= 4) gplColors.error else gplColors.onGoldSoft,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        GplAnimatedProgressBar(
            progress = (timeLeft / 12f).coerceIn(0f, 1f),
            height = 6.dp,
            fillColor = if (timeLeft <= 4) gplColors.error else gplColors.success
        )
    }
}
