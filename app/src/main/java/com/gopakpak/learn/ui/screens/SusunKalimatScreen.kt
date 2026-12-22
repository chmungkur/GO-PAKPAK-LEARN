package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.SusunKalimatData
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
import com.gopakpak.learn.ui.components.stringSetSaver
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import androidx.compose.material3.CircularProgressIndicator
import com.gopakpak.learn.SusunKalimatQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class SentenceRoundItem(
    val maskedSentence: String,
    val fullSentence: String,
    val meaning: String,
    val answerWord: String,
    val options: List<String>
)

internal fun matchWordCasing(candidate: String, templateWord: String): String {
    val trimmed = candidate.trim()
    if (trimmed.isEmpty() || templateWord.isEmpty()) return trimmed
    val letters = templateWord.filter { it.isLetter() }
    return when {
        letters.isNotEmpty() && letters.all { it.isUpperCase() } -> trimmed.uppercase(Locale.ROOT)
        templateWord.firstOrNull()?.isUpperCase() == true -> {
            trimmed.lowercase(Locale.ROOT).replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        }
        else -> trimmed.lowercase(Locale.ROOT)
    }
}

internal fun calculateSusunKalimatOutcome(
    totalRounds: Int,
    correctCount: Int,
    mistakes: Int,
    autoFilledCount: Int
): Pair<Boolean, Int> {
    if (totalRounds <= 0) return false to 0
    val minToPass = ((totalRounds + 1) / 2).coerceAtLeast(3).coerceAtMost(totalRounds)
    val manualCorrect = (correctCount - autoFilledCount).coerceAtLeast(0)
    val passed = manualCorrect >= minToPass
    val rawStars = when {
        !passed -> 0
        correctCount >= totalRounds && mistakes <= 1 -> 3
        correctCount >= (totalRounds - 2).coerceAtLeast(minToPass + 1) -> 2
        else -> 1
    }
    val starCap = when {
        autoFilledCount >= 2 -> 1
        autoFilledCount == 1 -> 2
        else -> 3
    }
    return passed to minOf(rawStars, starCap)
}

@Composable
fun SusunKalimatScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, correctCount: Int, mistakes: Int, passed: Boolean) -> Unit,
    onExitToHub: () -> Unit,
    voiceOver: GplVoiceOverCoordinator? = null
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    var sentenceDataResult by remember(context) {
        mutableStateOf<Result<List<SusunKalimatQuestion>>?>(
            SusunKalimatData.cachedOrNull()?.let { Result.success(it) }
        )
    }
    LaunchedEffect(context) {
        if (sentenceDataResult == null) {
            sentenceDataResult = withContext(Dispatchers.IO) {
                runCatching { SusunKalimatData.load(context) }
            }
        }
    }
    val scope = rememberCoroutineScope()

    val gameSummary = uiState.gameSummaries["susun_kalimat"]
    val unlockedLevel = (gameSummary?.unlockedLevel ?: 1).coerceIn(1, 10)
    var activeLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    var seed by rememberSaveable { mutableIntStateOf(kotlin.random.Random.nextInt()) }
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
        if (sentenceDataResult?.isFailure == true) {
            GplCenteredContainer {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        "Data kalimat gagal dimuat",
                        style = MaterialTheme.typography.titleLarge,
                        color = gplColors.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Periksa file susun_kalimat.json. Permainan tidak dapat dilanjutkan sebelum data diperbaiki.",
                        color = gplColors.textSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onExitToHub) {
                        Text("Kembali")
                    }
                }
            }
        } else if (activeLevel == null) {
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
                                Text("✍️ Susun Kalimat Pakpak", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Pilih kata yang tepat untuk melengkapi kalimat bahasa Pakpak sesuai maknanya.",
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
                    val roundCount = 4 + level
                    val unlocked = level <= unlockedLevel
                    val completedKey = GplRepository.bonusGameLevelKey("susun_kalimat", level)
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
                                    seed = kotlin.random.Random.nextInt()
                                    activeLevel = level
                                }
                                .testTag("sk_level_$level")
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
                                    Text("$roundCount Kalimat Rumpang", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            seed = kotlin.random.Random.nextInt()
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
        } else if (sentenceDataResult == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = gplColors.gold)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Menyiapkan kalimat Pakpak...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = gplColors.textSecondary
                    )
                }
            }
        } else {
            val level = activeLevel ?: return@Box
            val count = 4 + level
            val sentenceQuestions = sentenceDataResult?.getOrNull().orEmpty()
            val wordPool = remember(sentenceQuestions) {
                sentenceQuestions
                    .flatMap { question ->
                        question.sentence.trim().split(Regex("\\s+"))
                    }
                    .map { token ->
                        token.dropLast(token.takeLastWhile { it in ".,!?;:" }.length)
                    }
                    .filter { it.length >= 2 }
                    .distinctBy { it.lowercase() }
            }
            val rounds: List<SentenceRoundItem> = remember(level, seed, sentenceQuestions, wordPool) {
                sentenceQuestions
                    .shuffled(kotlin.random.Random(seed))
                    .take((4 + level).coerceAtMost(sentenceQuestions.size))
                    .mapIndexed { questionIndex, q ->
                        val tokens = q.sentence.trim().split(Regex("\\s+"))
                        val candidateIndices = tokens.indices.filter { idx ->
                            val token = tokens[idx]
                            val stripped = token.dropLast(token.takeLastWhile { ch -> ch in ".,!?;:" }.length)
                            stripped.length >= 2
                        }
                        val blankRng = kotlin.random.Random(seed + questionIndex)
                        val blankIdx = if (candidateIndices.isNotEmpty()) {
                            candidateIndices[blankRng.nextInt(candidateIndices.size)]
                        } else {
                            blankRng.nextInt(tokens.size)
                        }
                        val originalToken = tokens[blankIdx]
                        val suffix = originalToken.takeLastWhile { it in ".,!?;:" }
                        val targetWord = originalToken.dropLast(suffix.length)
                        val masked = tokens.mapIndexed { i, word ->
                            if (i == blankIdx) "_____$suffix" else word
                        }.joinToString(" ")

                        val distractors = wordPool
                            .map { matchWordCasing(it, targetWord) }
                            .filter { !it.equals(targetWord, true) }
                            .distinctBy { it.lowercase(Locale.ROOT) }
                            .shuffled(kotlin.random.Random(seed + questionIndex + 1000))
                            .take(3)

                        SentenceRoundItem(
                            maskedSentence = masked,
                            fullSentence = q.sentence,
                            meaning = q.meaning,
                            answerWord = targetWord,
                            options = (distractors + targetWord)
                                .shuffled(kotlin.random.Random(seed + questionIndex + 2000))
                        )
                    }
            }

            var index by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var score by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var correctCount by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var mistakes by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var autoFilledCount by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var combo by rememberSaveable(level, seed) { mutableIntStateOf(0) }
            var finished by rememberSaveable(level, seed) { mutableStateOf(false) }
            var resultRecorded by rememberSaveable(level, seed) { mutableStateOf(false) }
            var confettiTrigger by remember(level, seed) { mutableIntStateOf(0) }
            var shakeTrigger by remember(level, seed) { mutableIntStateOf(0) }

            var chosenWord by rememberSaveable(level, seed, index) { mutableStateOf<String?>(null) }
            var hiddenOptions by rememberSaveable(level, seed, index, stateSaver = stringSetSaver()) {
                mutableStateOf(setOf<String>())
            }
            val actionGuard = remember(level, seed, index) { CoinActionTransactionGuard() }
            val actionInFlight by actionGuard.isInFlight.collectAsState()
            var showExitConfirm by rememberSaveable(level, seed) { mutableStateOf(false) }

            val arenaKey = "sk:$level:$seed"
            val initialBestScore = remember(arenaKey) { gameSummary?.bestScore ?: 0 }

            DisposableEffect(arenaKey, voiceOver) {
                voiceOver?.enterArena(arenaKey, finished)
                onDispose { voiceOver?.suspendArena(arenaKey) }
            }
            LaunchedEffect(arenaKey, finished, voiceOver) {
                voiceOver?.updateArenaFinished(arenaKey, finished)
            }
            LaunchedEffect(arenaKey, rounds.size, finished, voiceOver) {
                if (rounds.isNotEmpty() && !finished) {
                    voiceOver?.trigger(arenaKey, GplVoiceClip.SK_START, dedupKey = "start")
                }
            }

            val hasActiveProgress = !finished && rounds.isNotEmpty() && (
                index > 0 ||
                    correctCount > 0 ||
                    mistakes > 0 ||
                    autoFilledCount > 0 ||
                    chosenWord != null ||
                    hiddenOptions.isNotEmpty()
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

            LaunchedEffect(finished, level, seed) {
                if (finished && rounds.isNotEmpty() && !resultRecorded) {
                    resultRecorded = true
                    val (passed, stars) = calculateSusunKalimatOutcome(
                        totalRounds = rounds.size,
                        correctCount = correctCount,
                        mistakes = mistakes,
                        autoFilledCount = autoFilledCount
                    )
                    if (passed) confettiTrigger++
                    onPlaySfx(if (passed) GplSfx.LEVEL_WIN else GplSfx.WRONG)
                    onRecordResult(level, score, stars, correctCount, mistakes, passed)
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

            LaunchedEffect(level, seed, index, finished) {
                arenaListState.scrollToItem(0)
            }

            LazyColumn(
                state = arenaListState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sk_arena_list")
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
                                    text = "Susun Kalimat • Level $level",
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
                            progress = if (rounds.isEmpty()) 0f else (index + 1f) / rounds.size.toFloat()
                        )
                    }
                }

                if (finished || rounds.isEmpty()) {
                    val (passed, stars) = calculateSusunKalimatOutcome(
                        totalRounds = rounds.size,
                        correctCount = correctCount,
                        mistakes = mistakes,
                        autoFilledCount = autoFilledCount
                    )
                    val xpReward = if (passed) 40 + stars * 15 else 15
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
                                    Text(if (passed) "✨" else "💪", style = MaterialTheme.typography.displaySmall)
                                    Text(
                                        text = if (passed) "Level $level Selesai!" else "Belum Tuntas — Coba Lagi!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    GplStarRatingRow(stars = stars, starSize = 30.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Skor: $score • Benar: $correctCount/${rounds.size}", style = MaterialTheme.typography.titleMedium, color = gplColors.brandAccent)
                                    Spacer(Modifier.height(8.dp))
                                    GplRewardBannerPill(xp = xpReward, coins = coinReward)
                                    Spacer(Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { seed = kotlin.random.Random.nextInt() }, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Ulangi")
                                        }
                                        Button(
                                            onClick = {
                                                if (passed && level < 10) {
                                                    seed = kotlin.random.Random.nextInt()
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
                    val item = rounds[index]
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
                                            Text("Kalimat ${index + 1}/${rounds.size}", style = MaterialTheme.typography.labelLarge, color = gplColors.brandAccent)
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = gplColors.goldSoft
                                            ) {
                                                Text(
                                                    text = "✍️ Kalimat Pakpak",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.onGoldSoft,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = gplColors.surfaceAlt,
                                            border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = if (chosenWord != null) item.fullSentence else item.maskedSentence,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    color = gplColors.textPrimary
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = "Arti: ${item.meaning}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontStyle = FontStyle.Italic,
                                                    color = gplColors.textSecondary
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(16.dp))

                                        item.options.forEachIndexed { optIdx, opt ->
                                            if (opt in hiddenOptions) return@forEachIndexed
                                            val locked = chosenWord != null
                                            val isRight = opt.equals(item.answerWord, ignoreCase = true)
                                            val isChosen = opt == chosenWord
                                            val bg = when {
                                                !locked -> gplColors.surfaceAlt
                                                isRight -> gplColors.success.copy(alpha = 0.16f)
                                                isChosen -> gplColors.error.copy(alpha = 0.16f)
                                                else -> gplColors.surfaceAlt
                                            }
                                            val borderColor = when {
                                                !locked -> gplColors.border
                                                isRight -> gplColors.success
                                                isChosen -> gplColors.error
                                                else -> gplColors.border
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = bg,
                                                border = BorderStroke(1.3.dp, borderColor),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(enabled = !locked) {
                                                        chosenWord = opt
                                                        if (isRight) {
                                                            combo++
                                                            correctCount++
                                                            score += 100 + combo * 20
                                                            onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                            voiceOver?.trigger(
                                                                arenaKey = arenaKey,
                                                                clip = if (combo >= 3) GplVoiceClip.COMMON_PRAISE_COMBO else GplVoiceClip.correctVariant(index + score)
                                                            )
                                                        } else {
                                                            combo = 0
                                                            mistakes++
                                                            shakeTrigger++
                                                            onPlaySfx(GplSfx.WRONG)
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.wrongVariant(index + mistakes))
                                                        }
                                                    }
                                                    .testTag("sk_option_$optIdx")
                                            ) {
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = gplColors.textPrimary,
                                                    modifier = Modifier.padding(14.dp)
                                                )
                                            }
                                        }

                                        if (chosenWord == null) {
                                            val hintUsed = hiddenOptions.isNotEmpty()
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    enabled = !hintUsed && chosenWord == null && !actionInFlight,
                                                    onClick = {
                                                        if (actionInFlight || chosenWord != null) return@OutlinedButton
                                                        if (hiddenOptions.isNotEmpty()) {
                                                            notice = "Hint sudah digunakan untuk kalimat ini."
                                                            return@OutlinedButton
                                                        }
                                                        val wrongs = item.options.filter { !it.equals(item.answerWord, true) && it !in hiddenOptions }
                                                        if (wrongs.isEmpty()) {
                                                            notice = "Tidak ada pilihan salah tersisa."
                                                            return@OutlinedButton
                                                        }
                                                        val snapLevel = level
                                                        val snapSeed = seed
                                                        val snapIndex = index
                                                        actionGuard.launchExclusive(
                                                            scope = scope,
                                                            onFailure = {
                                                                notice = "Transaksi koin gagal diproses."
                                                            }
                                                        ) {
                                                            if (onSpendCoins(15, "Petunjuk Susun Kalimat")) {
                                                                val stillValid = activeLevel == snapLevel &&
                                                                    seed == snapSeed &&
                                                                    index == snapIndex &&
                                                                    !finished &&
                                                                    chosenWord == null &&
                                                                    hiddenOptions.isEmpty()
                                                                if (stillValid) {
                                                                    hiddenOptions = hiddenOptions + wrongs.take(2)
                                                                    onPlaySfx(GplSfx.TAP)
                                                                    voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_HINT_USED, dedupKey = "sk_hint_r$snapIndex")
                                                                } else {
                                                                    onEarnCoins(15, "Pengembalian Hint Susun Kalimat")
                                                                    notice = "Soal berubah saat memproses petunjuk. Koin dikembalikan."
                                                                }
                                                            } else {
                                                                notice = "Koin tidak cukup (butuh 15 koin)."
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("sk_hint_button")
                                                ) {
                                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (hintUsed) "Hint Terpakai" else "Hint (15)")
                                                }
                                                OutlinedButton(
                                                    enabled = chosenWord == null && !actionInFlight,
                                                    onClick = {
                                                        if (actionInFlight || chosenWord != null) return@OutlinedButton
                                                        val snapLevel = level
                                                        val snapSeed = seed
                                                        val snapIndex = index
                                                        val snapAnswer = item.answerWord
                                                        actionGuard.launchExclusive(
                                                            scope = scope,
                                                            onFailure = {
                                                                notice = "Transaksi koin gagal diproses."
                                                            }
                                                        ) {
                                                            if (onSpendCoins(25, "Auto-Isi Susun Kalimat")) {
                                                                val stillValid = activeLevel == snapLevel &&
                                                                    seed == snapSeed &&
                                                                    index == snapIndex &&
                                                                    !finished &&
                                                                    chosenWord == null
                                                                if (stillValid) {
                                                                    chosenWord = snapAnswer
                                                                    correctCount++
                                                                    autoFilledCount++
                                                                    score += 75
                                                                    onPlaySfx(GplSfx.CORRECT)
                                                                    voiceOver?.trigger(arenaKey, GplVoiceClip.SK_AUTO_FILL)
                                                                } else {
                                                                    onEarnCoins(25, "Pengembalian Auto-Isi Susun Kalimat")
                                                                    notice = "Soal berubah saat memproses bantuan. Koin dikembalikan."
                                                                }
                                                            } else {
                                                                notice = "Koin tidak cukup (butuh 25 koin)."
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("sk_auto_button")
                                                ) {
                                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Isi (25)")
                                                }
                                            }
                                        } else {
                                            val isAnswerRight = chosenWord.equals(item.answerWord, ignoreCase = true)
                                            val feedbackColor = if (isAnswerRight) gplColors.success else gplColors.error
                                            val feedbackRequester = remember { BringIntoViewRequester() }
                                            LaunchedEffect(index, chosenWord) {
                                                delay(80)
                                                feedbackRequester.bringIntoView()
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .bringIntoViewRequester(feedbackRequester)
                                            ) {
                                                Spacer(Modifier.height(12.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = feedbackColor.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, feedbackColor.copy(alpha = 0.5f)),
                                                    modifier = Modifier.fillMaxWidth().testTag("sk_feedback_banner")
                                                ) {
                                                    Text(
                                                        text = if (isAnswerRight) {
                                                            "Tepat! Kalimat lengkap: \"${item.fullSentence}\""
                                                        } else {
                                                            "Kurang tepat. Kata benar: ${item.answerWord}"
                                                        },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = feedbackColor,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                Button(
                                                    onClick = {
                                                        if (index + 1 >= rounds.size) {
                                                            finished = true
                                                        } else {
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_NEXT_CHALLENGE)
                                                            index++
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = gplColors.actionContainer,
                                                        contentColor = gplColors.onActionContainer
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("sk_next_button")
                                                ) {
                                                    Text(if (index + 1 >= rounds.size) "Lihat Hasil" else "Kalimat Berikutnya")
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
                    message = "Kamu sudah mengerjakan kalimat ${index + 1}/${rounds.size}. Jika keluar sekarang, progres ronde ini akan direset.",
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
                delay(2000)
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
                    .testTag("sk_notice_banner")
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
