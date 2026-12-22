package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.CocokkanKataData
import com.gopakpak.learn.CocokkanKataDeckManager
import com.gopakpak.learn.QuizPair
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.audio.GplVoiceClip
import com.gopakpak.learn.audio.GplVoiceOverCoordinator
import com.gopakpak.learn.audio.VoiceOverRequestItem
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplAnimatedScoreComboPill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplConfettiBurstOverlay
import com.gopakpak.learn.ui.components.GplExitRoundConfirmDialog
import com.gopakpak.learn.ui.components.GplGameProgressSummaryPill
import com.gopakpak.learn.ui.components.GplRewardBannerPill
import com.gopakpak.learn.ui.components.GplShakeContainer
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.components.MutableLongBookmark
import com.gopakpak.learn.ui.components.intSetSaver
import com.gopakpak.learn.ui.components.longBookmarkSaver
import com.gopakpak.learn.ui.components.rememberIsForeground
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val cocokkanDeckSaver = listSaver<List<QuizPair>, String>(
    save = { list -> list.flatMap { listOf(it.pakpak, it.indonesia) } },
    restore = { flat ->
        flat.chunked(2).mapNotNull { chunk ->
            if (chunk.size == 2) QuizPair(chunk[0], chunk[1]) else null
        }
    }
)

internal fun calculateCocokkanKataOutcome(
    deckSize: Int,
    mistakes: Int,
    autoSolvedCount: Int
): Pair<Boolean, Int> {
    if (deckSize <= 0) return false to 0
    val manualSolved = (deckSize - autoSolvedCount).coerceAtLeast(0)
    val minManualRequired = ((deckSize + 1) / 2).coerceAtLeast(2).coerceAtMost(deckSize)
    val passed = mistakes < deckSize && manualSolved >= minManualRequired
    val rawStars = when {
        !passed -> 0
        mistakes == 0 -> 3
        mistakes <= 2 -> 2
        else -> 1
    }
    val starCap = when {
        autoSolvedCount >= 2 -> 1
        autoSolvedCount == 1 -> 2
        else -> 3
    }
    return passed to minOf(rawStars, starCap)
}

@Composable
fun CocokkanKataScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, matchedPairs: Int, mistakes: Int, passed: Boolean) -> Unit,
    onExitToHub: () -> Unit,
    voiceOver: GplVoiceOverCoordinator? = null
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val gameSummary = uiState.gameSummaries["cocokkan_kata"]
    val unlockedLevel = (gameSummary?.unlockedLevel ?: 1).coerceIn(1, 10)
    var activeLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    var notice by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeLevel != null) {
        activeLevel = null
    }

    LaunchedEffect(activeLevel, voiceOver) {
        if (activeLevel == null) {
            voiceOver?.exitAllArenas()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeLevel == null) {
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
                                Text("🃏 Cocokkan Kata Pakpak", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Hafalkan pasangan kosakata selama beberapa detik, lalu cocokkan pasangan yang tepat!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                                Spacer(Modifier.height(10.dp))
                                GplGameProgressSummaryPill(
                                    unlockedLevel = unlockedLevel,
                                    maxLevel = 10,
                                    bestScore = gameSummary?.bestScore ?: 0
                                )
                            }
                        }
                    }
                }

                items(10, key = { it + 1 }) { idx ->
                    val level = idx + 1
                    val pairCount = when (level) {
                        1 -> 4
                        2 -> 5
                        3 -> 6
                        else -> 8
                    }
                    val unlocked = level <= unlockedLevel
                    val completedKey = GplRepository.bonusGameLevelKey("cocokkan_kata", level)
                    val completed = (completedKey in uiState.completedContentKeys) || (level < unlockedLevel)
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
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
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = unlocked) {
                                    onPlaySfx(GplSfx.TAP)
                                    seed = Random.nextInt()
                                    activeLevel = level
                                }
                                .testTag("ck_level_$level")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (completed) "Level $level • Selesai ✓" else "Level $level",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (completed) gplColors.success else gplColors.textPrimary
                                    )
                                    Text("$pairCount Pasangan Kosakata", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            seed = Random.nextInt()
                                            activeLevel = level
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        )
                                    ) {
                                        Text(if (completed) "Ulangi" else "Mainkan")
                                    }
                                } else {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Level $level terkunci", tint = gplColors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val level = activeLevel ?: return@Box
            val pairCount = when (level) {
                1 -> 4
                2 -> 5
                3 -> 6
                else -> 8
            }
            val deck: List<QuizPair> = rememberSaveable(level, seed, saver = cocokkanDeckSaver) {
                val picked = CocokkanKataDeckManager.select(context, CocokkanKataData.pairs, pairCount, Random(seed + 100))
                if (picked.size == pairCount) {
                    picked
                } else {
                    val seenIndo = HashSet<String>()
                    val seenPakpak = HashSet<String>()
                    CocokkanKataData.pairs
                        .shuffled(Random(seed + 200))
                        .filter { pair ->
                            val indoKey = pair.indonesia.trim().lowercase()
                            val pakpakKey = pair.pakpak.trim().lowercase()
                            indoKey.isNotBlank() && pakpakKey.isNotBlank() &&
                                indoKey != pakpakKey &&
                                seenIndo.add(indoKey) && seenPakpak.add(pakpakKey)
                        }
                        .take(pairCount)
                }
            }
            val indexedDeck: List<IndexedValue<QuizPair>> = remember(deck) {
                deck.withIndex().toList()
            }
            val rightShuffled: List<IndexedValue<QuizPair>> = remember(indexedDeck, seed) {
                indexedDeck.shuffled(Random(seed + 300))
            }

            val isForeground = rememberIsForeground()
            val previewBookmark = rememberSaveable(level, seed, saver = longBookmarkSaver()) {
                MutableLongBookmark(3_000L)
            }
            var previewLeft by rememberSaveable(level, seed) { mutableIntStateOf(3) }
            var matchedIndices by rememberSaveable(level, seed, stateSaver = intSetSaver()) {
                mutableStateOf(setOf<Int>())
            }
            var selectedLeftIdx by rememberSaveable(level, seed) { mutableStateOf<Int?>(null) }
            var wrongPair by remember(level, seed) { mutableStateOf<Pair<Int, Int>?>(null) }
            var hintedIdx by rememberSaveable(level, seed) { mutableStateOf<Int?>(null) }
            var mistakes by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var autoSolvedCount by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var combo by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var score by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var finished by rememberSaveable(level, seed) { mutableStateOf(false) }
            var resultRecorded by rememberSaveable(level, seed) { mutableStateOf(false) }
            val actionGuard = remember(level, seed) { CoinActionTransactionGuard() }
            val actionInFlight by actionGuard.isInFlight.collectAsState()
            var confettiTrigger by remember(level, seed) { mutableIntStateOf(0) }
            var shakeTrigger by remember(level, seed) { mutableIntStateOf(0) }
            var showExitConfirm by rememberSaveable(level, seed) { mutableStateOf(false) }
            var previewDoneAnnounced by rememberSaveable(level, seed) { mutableStateOf(false) }

            val arenaKey = "ck:$level:$seed"
            val initialBestScore = remember(arenaKey) { gameSummary?.bestScore ?: 0 }

            DisposableEffect(arenaKey, voiceOver) {
                voiceOver?.enterArena(arenaKey, finished)
                onDispose { voiceOver?.suspendArena(arenaKey) }
            }
            LaunchedEffect(arenaKey, finished, voiceOver) {
                voiceOver?.updateArenaFinished(arenaKey, finished)
            }
            LaunchedEffect(arenaKey, deck.size, finished, voiceOver) {
                if (deck.isNotEmpty() && !finished) {
                    voiceOver?.trigger(arenaKey, GplVoiceClip.CK_START_PREVIEW, dedupKey = "start")
                }
            }
            LaunchedEffect(arenaKey, previewLeft, finished, voiceOver) {
                if (!finished && previewLeft == 0 && !previewDoneAnnounced) {
                    previewDoneAnnounced = true
                    voiceOver?.trigger(arenaKey, GplVoiceClip.CK_PREVIEW_DONE, dedupKey = "preview_done")
                }
            }

            val hasActiveProgress = !finished && deck.isNotEmpty() && (
                matchedIndices.isNotEmpty() ||
                    selectedLeftIdx != null ||
                    hintedIdx != null ||
                    mistakes > 0 ||
                    autoSolvedCount > 0
            )
            fun requestExit() {
                if (hasActiveProgress) {
                    showExitConfirm = true
                } else {
                    voiceOver?.exitArena(arenaKey)
                    activeLevel = null
                }
            }

            BackHandler(enabled = true) {
                if (showExitConfirm) {
                    showExitConfirm = false
                } else {
                    requestExit()
                }
            }

            LaunchedEffect(level, seed, isForeground) {
                if (isForeground) {
                    val stepMs = 250L
                    while (previewBookmark.value > 0L) {
                        delay(stepMs)
                        val rem = (previewBookmark.value - stepMs).coerceAtLeast(0L)
                        previewBookmark.value = rem
                        val sec = if (rem <= 0L) 0 else ((rem + 999L) / 1000L).toInt().coerceIn(0, 3)
                        if (sec != previewLeft) {
                            previewLeft = sec
                        }
                    }
                }
            }

            LaunchedEffect(wrongPair) {
                if (wrongPair != null) {
                    delay(650)
                    wrongPair = null
                }
            }

            LaunchedEffect(matchedIndices.size, level, seed) {
                if (deck.isNotEmpty() && matchedIndices.size == deck.size) {
                    if (!finished) finished = true
                    if (!resultRecorded) {
                        resultRecorded = true
                        val (passed, stars) = calculateCocokkanKataOutcome(deck.size, mistakes, autoSolvedCount)
                        if (passed) confettiTrigger++
                        onPlaySfx(if (passed) GplSfx.LEVEL_WIN else GplSfx.WRONG)
                        onRecordResult(level, score, stars, deck.size, mistakes, passed)
                        val statusClip = when {
                            passed -> GplVoiceClip.COMMON_LEVEL_COMPLETE
                            mistakes >= deck.size -> GplVoiceClip.COMMON_LEVEL_FAILED
                            else -> GplVoiceClip.CK_FAIL_AUTOMATCH
                        }
                        val isNewRecord = passed && initialBestScore > 0 && score > initialBestScore
                        val seq = buildList {
                            add(VoiceOverRequestItem(statusClip, "result_status"))
                            GplVoiceClip.starClip(stars)?.let { add(VoiceOverRequestItem(it, "result_stars")) }
                            add(VoiceOverRequestItem(GplVoiceClip.COMMON_REWARD_EARNED, "result_reward"))
                            if (isNewRecord) add(VoiceOverRequestItem(GplVoiceClip.COMMON_NEW_RECORD, "result_record"))
                        }
                        voiceOver?.enqueueSequence(arenaKey, seq)
                    }
                }
            }

            val arenaListState = rememberLazyListState()

            LaunchedEffect(level, seed, finished) {
                arenaListState.scrollToItem(0)
            }

            LazyColumn(
                state = arenaListState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ck_arena_list")
            ) {
                item {
                    GplCenteredContainer {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Cocokkan Kata • Level $level",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gplColors.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                GplAnimatedScoreComboPill(score = score, combo = combo)
                            }
                            OutlinedButton(
                                onClick = { requestExit() },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) { Text("Level") }
                        }
                        Spacer(Modifier.height(8.dp))
                        GplAnimatedProgressBar(
                            progress = if (deck.isEmpty()) 0f else matchedIndices.size.toFloat() / deck.size.toFloat()
                        )
                    }
                }

                if (!finished) {
                    val chosenLeft = selectedLeftIdx?.let { deck.getOrNull(it) }
                    val statusText = when {
                        previewLeft > 0 -> "👀 Mode Pratinjau Memori ($previewLeft dtk) — Ingat posisinya!"
                        chosenLeft != null -> "Dipilih: \"${chosenLeft.pakpak}\" — ketuk padanan Indonesianya di kanan."
                        else -> "Ketuk kata Pakpak di kiri, lalu ketuk padanan Indonesianya di kanan."
                    }
                    val highlightStatus = previewLeft > 0 || chosenLeft != null
                    item(key = "ck_status_banner") {
                        GplCenteredContainer {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (highlightStatus) gplColors.goldSoft else gplColors.surfaceAlt,
                                border = BorderStroke(
                                    1.dp,
                                    if (highlightStatus) gplColors.gold.copy(alpha = 0.6f) else gplColors.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (highlightStatus) gplColors.onGoldSoft else gplColors.textSecondary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (finished) {
                    val (passed, stars) = calculateCocokkanKataOutcome(deck.size, mistakes, autoSolvedCount)
                    val xpReward = if (passed) 35 + stars * 15 else 15
                    val coinReward = if (passed) 12 + stars * 6 else 3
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
                                    Text(if (passed) "🎊" else "💪", style = MaterialTheme.typography.displaySmall)
                                    Text(
                                        text = when {
                                            passed -> "Semua Pasangan Cocok!"
                                            mistakes >= deck.size -> "Terlalu Banyak Salah ($mistakes)"
                                            else -> "Gunakan Lebih Sedikit Auto-Match"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    GplStarRatingRow(stars = stars, starSize = 30.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Skor Akhir: $score", style = MaterialTheme.typography.titleMedium, color = gplColors.brandAccent)
                                    Spacer(Modifier.height(8.dp))
                                    GplRewardBannerPill(xp = xpReward, coins = coinReward)
                                    Spacer(Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { seed = Random.nextInt() }, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Main Lagi")
                                        }
                                        Button(
                                            onClick = {
                                                if (passed && level < 10) {
                                                    seed = Random.nextInt()
                                                    activeLevel = level + 1
                                                } else {
                                                    voiceOver?.exitArena(arenaKey)
                                                    activeLevel = null
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = gplColors.actionContainer,
                                                contentColor = gplColors.onActionContainer
                                            ),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(if (passed && level < 10) "Level ${level + 1}" else "Daftar Level")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        GplCenteredContainer {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Pakpak", style = MaterialTheme.typography.labelLarge, color = gplColors.brandAccent)
                                    deck.forEachIndexed { idx, pair ->
                                        val isMatched = idx in matchedIndices
                                        val isSelected = selectedLeftIdx == idx
                                        val isHinted = hintedIdx == idx
                                        val isWrong = wrongPair?.first == idx
                                        GplShakeContainer(shakeKey = if (isWrong) shakeTrigger else 0) {
                                            MatchTileCard(
                                                text = pair.pakpak,
                                                isMatched = isMatched,
                                                isSelected = isSelected || isHinted,
                                                isWrong = isWrong,
                                                enabled = previewLeft == 0 && !isMatched,
                                                tag = "ck_left_$idx",
                                                onClick = {
                                                    onPlaySfx(GplSfx.TAP)
                                                    wrongPair = null
                                                    hintedIdx = null
                                                    selectedLeftIdx = if (selectedLeftIdx == idx) null else idx
                                                }
                                            )
                                        }
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Indonesia", style = MaterialTheme.typography.labelLarge, color = gplColors.brandAccent)
                                    val displayRight = if (previewLeft > 0) indexedDeck else rightShuffled
                                    displayRight.forEachIndexed { visualIdx, indexedPair ->
                                        val pairIdx = indexedPair.index
                                        val pair = indexedPair.value
                                        val isMatched = pairIdx in matchedIndices
                                        val isHinted = hintedIdx == pairIdx
                                        val isWrong = wrongPair?.second == pairIdx
                                        GplShakeContainer(shakeKey = if (isWrong) shakeTrigger else 0) {
                                            MatchTileCard(
                                                text = pair.indonesia,
                                                isMatched = isMatched,
                                                isSelected = isHinted,
                                                isWrong = isWrong,
                                                enabled = previewLeft == 0 && !isMatched,
                                                tag = "ck_right_$visualIdx",
                                                onClick = {
                                                    val leftIdx = selectedLeftIdx
                                                    if (leftIdx == null) {
                                                        notice = "Pilih kata Pakpak di sebelah kiri terlebih dahulu."
                                                        return@MatchTileCard
                                                    }
                                                    if (leftIdx == pairIdx) {
                                                        val willFinish = matchedIndices.size + 1 >= deck.size
                                                        matchedIndices = matchedIndices + leftIdx
                                                        selectedLeftIdx = null
                                                        hintedIdx = null
                                                        combo++
                                                        score += 100 + combo * 25
                                                        onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                        if (!willFinish) {
                                                            voiceOver?.trigger(
                                                                arenaKey = arenaKey,
                                                                clip = if (combo >= 3) GplVoiceClip.COMMON_PRAISE_COMBO else GplVoiceClip.correctVariant(matchedIndices.size)
                                                            )
                                                        }
                                                    } else {
                                                        mistakes++
                                                        combo = 0
                                                        shakeTrigger++
                                                        wrongPair = leftIdx to pairIdx
                                                        selectedLeftIdx = null
                                                        onPlaySfx(GplSfx.WRONG)
                                                        voiceOver?.trigger(arenaKey, GplVoiceClip.wrongVariant(mistakes))
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GplCenteredContainer {
                            val hasUnmatched = matchedIndices.size < deck.size
                            val hintCanUse = previewLeft == 0 && !finished && hintedIdx == null && hasUnmatched && !actionInFlight
                            val autoCanUse = previewLeft == 0 && !finished && hasUnmatched && !actionInFlight
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    enabled = hintCanUse,
                                    onClick = {
                                        if (previewLeft > 0 || finished || hintedIdx != null || actionInFlight) return@OutlinedButton
                                        val targetIdx = selectedLeftIdx?.takeIf { it !in matchedIndices }
                                            ?: deck.indices.firstOrNull { it !in matchedIndices }
                                            ?: return@OutlinedButton
                                        val snapLevel = level
                                        val snapSeed = seed
                                        actionGuard.launchExclusive(
                                            scope = scope,
                                            onFailure = {
                                                notice = "Transaksi koin gagal diproses."
                                            }
                                        ) {
                                            if (onSpendCoins(20, "Petunjuk Cocokkan Kata")) {
                                                val stillValid = activeLevel == snapLevel &&
                                                    seed == snapSeed &&
                                                    !finished &&
                                                    previewLeft == 0 &&
                                                    hintedIdx == null &&
                                                    targetIdx !in matchedIndices
                                                if (stillValid) {
                                                    hintedIdx = targetIdx
                                                    selectedLeftIdx = targetIdx
                                                    voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_HINT_USED)
                                                } else {
                                                    onEarnCoins(20, "Pengembalian Hint Cocokkan Kata")
                                                    notice = "Papan berubah saat memproses petunjuk. Koin dikembalikan."
                                                }
                                            } else {
                                                notice = "Koin tidak cukup (butuh 20 koin)."
                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ck_hint_button")
                                ) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (hintedIdx != null) "Disorot" else "Hint (20)")
                                }
                                OutlinedButton(
                                    enabled = autoCanUse,
                                    onClick = {
                                        if (previewLeft > 0 || finished || actionInFlight) return@OutlinedButton
                                        val targetIdx = selectedLeftIdx?.takeIf { it !in matchedIndices }
                                            ?: deck.indices.firstOrNull { it !in matchedIndices }
                                            ?: return@OutlinedButton
                                        val snapLevel = level
                                        val snapSeed = seed
                                        actionGuard.launchExclusive(
                                            scope = scope,
                                            onFailure = {
                                                notice = "Transaksi koin gagal diproses."
                                            }
                                        ) {
                                            if (onSpendCoins(30, "Auto-Match Cocokkan Kata")) {
                                                val stillValid = activeLevel == snapLevel &&
                                                    seed == snapSeed &&
                                                    !finished &&
                                                    previewLeft == 0 &&
                                                    targetIdx !in matchedIndices
                                                if (stillValid) {
                                                    val willFinish = matchedIndices.size + 1 >= deck.size
                                                    matchedIndices = matchedIndices + targetIdx
                                                    selectedLeftIdx = null
                                                    hintedIdx = null
                                                    autoSolvedCount++
                                                    score += 80
                                                    onPlaySfx(GplSfx.CORRECT)
                                                    if (!willFinish) {
                                                        voiceOver?.trigger(arenaKey, GplVoiceClip.CK_AUTO_MATCH)
                                                    }
                                                } else {
                                                    onEarnCoins(30, "Pengembalian Auto-Match Cocokkan Kata")
                                                    notice = "Papan berubah saat memproses bantuan. Koin dikembalikan."
                                                }
                                            } else {
                                                notice = "Koin tidak cukup (butuh 30 koin)."
                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ck_auto_button")
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto (30)")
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
                    message = "Kamu sudah mencocokkan ${matchedIndices.size}/${deck.size} pasangan. Jika keluar sekarang, progres ronde ini akan direset.",
                    onConfirmLeave = {
                        showExitConfirm = false
                        voiceOver?.exitArena(arenaKey)
                        activeLevel = null
                    },
                    onDismissStay = { showExitConfirm = false }
                )
            }
        }

        notice?.let { msg ->
            LaunchedEffect(msg) {
                delay(2200)
                notice = null
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gplColors.toastContainer,
                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .testTag("ck_notice_banner")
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
private fun MatchTileCard(
    text: String,
    isMatched: Boolean,
    isSelected: Boolean,
    isWrong: Boolean,
    enabled: Boolean,
    tag: String = "",
    onClick: () -> Unit
) {
    val gplColors = LocalGplColors.current
    val bg by animateColorAsState(
        targetValue = when {
            isMatched -> gplColors.success.copy(alpha = 0.16f)
            isWrong -> gplColors.error.copy(alpha = 0.18f)
            isSelected -> gplColors.goldSoft
            else -> gplColors.surface
        },
        animationSpec = tween(durationMillis = 150),
        label = "match_tile_bg"
    )
    val border by animateColorAsState(
        targetValue = when {
            isMatched -> gplColors.success
            isWrong -> gplColors.error
            isSelected -> gplColors.gold
            else -> gplColors.border
        },
        animationSpec = tween(durationMillis = 150),
        label = "match_tile_border"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.4.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isMatched) gplColors.success else gplColors.textPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isMatched) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Cocok",
                    tint = gplColors.success,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
