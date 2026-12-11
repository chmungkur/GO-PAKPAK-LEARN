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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.GPLRewardLimitManager
import com.gopakpak.learn.SusunKalimatData
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.ui.components.GplAdaptiveBannerSlot
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplAnimatedScoreComboPill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplConfettiBurstOverlay
import com.gopakpak.learn.ui.components.GplRewardBannerPill
import com.gopakpak.learn.ui.components.GplShakeContainer
import com.gopakpak.learn.ui.components.findActivity
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class SentenceRoundItem(
    val maskedSentence: String,
    val fullSentence: String,
    val meaning: String,
    val answerWord: String,
    val options: List<String>
)

@Composable
fun SusunKalimatScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, correctCount: Int, mistakes: Int) -> Unit,
    onExitToHub: () -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
    val sentenceDataResult = remember(context) { runCatching { SusunKalimatData.load(context) } }
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()

    val rewardedAdReady by GPLAdsManager.rewardedAdReadyFlow.collectAsState()
    val rewardedSessionActive by GPLAdsManager.rewardedSessionActiveFlow.collectAsState()
    var rewardCooldownRemaining by remember {
        mutableStateOf(GPLRewardLimitManager.cooldownRemaining(context))
    }
    var rewardGateRevision by remember { mutableIntStateOf(0) }

    LaunchedEffect(rewardGateRevision) {
        while (true) {
            val remaining = GPLRewardLimitManager.cooldownRemaining(context)
            rewardCooldownRemaining = remaining
            if (remaining <= 0L) break
            delay(minOf(remaining, 1_000L))
        }
    }

    val rewardCount = GPLRewardLimitManager.rewardCount(context)
    val rewardButtonEnabled =
        activity != null &&
        rewardedAdReady &&
        !rewardedSessionActive &&
        rewardCooldownRemaining <= 0L &&
        rewardCount < GPLRewardLimitManager.DAILY_LIMIT &&
        GPLRewardLimitManager.canReceiveReward(context)

    val rewardButtonStatus = when {
        rewardedSessionActive -> "Iklan sedang berlangsung..."
        rewardCount >= GPLRewardLimitManager.DAILY_LIMIT -> "Batas hadiah harian tercapai."
        rewardCooldownRemaining > 0L ->
            "Tunggu ${((rewardCooldownRemaining + 999L) / 1_000L)} detik."
        !rewardedAdReady -> "Menyiapkan iklan..."
        activity == null -> "Iklan belum tersedia di tampilan ini."
        else -> "Siap mendapatkan 30 koin."
    }

    val unlockedLevel = (uiState.gameSummaries["susun_kalimat"]?.unlockedLevel ?: 1).coerceIn(1, 10)
    var activeLevel by remember { mutableStateOf<Int?>(null) }
    var seed by remember { mutableIntStateOf(kotlin.random.Random.nextInt()) }
    var notice by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeLevel != null) activeLevel = null else onExitToHub()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (sentenceDataResult.isFailure) {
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
                            }
                        }
                    }
                }

                items(10) { idx ->
                    val level = idx + 1
                    val roundCount = 4 + level
                    val unlocked = level <= unlockedLevel
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (unlocked) gplColors.surface else gplColors.surfaceAlt
                            ),
                            border = BorderStroke(1.dp, if (unlocked) gplColors.gold else gplColors.border),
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
                                Column {
                                    Text("Level $level", style = MaterialTheme.typography.titleMedium, color = gplColors.textPrimary)
                                    Text("$roundCount Kalimat Rumpang", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            seed = kotlin.random.Random.nextInt()
                                            activeLevel = level
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = gplColors.navy, contentColor = Color.White)
                                    ) {
                                        Text("Mainkan")
                                    }
                                } else {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Terkunci", tint = gplColors.textSecondary)
                                }
                            }
                        }
                    }
                }

                item {
                    GplCenteredContainer {
                        GplAdaptiveBannerSlot(placement = GPLAdsManager.BannerPlacement.GAME)
                    }
                }
            }
        } else {
            val level = activeLevel!!
            val count = 4 + level
            val sentenceQuestions = sentenceDataResult.getOrNull().orEmpty()
            val rounds: List<SentenceRoundItem> = remember(level, seed, sentenceQuestions) {
                val wordPool = sentenceQuestions
                    .flatMap { question ->
                        question.sentence.trim().split(Regex("\\s+"))
                    }
                    .map { token ->
                        token.dropLast(token.takeLastWhile { it in ".,!?;:" }.length)
                    }
                    .filter { it.length >= 2 }
                    .distinctBy { it.lowercase() }

                sentenceQuestions
                    .shuffled(kotlin.random.Random(seed))
                    .take((4 + level).coerceAtMost(sentenceQuestions.size))
                    .mapIndexed { questionIndex, q ->
                        val tokens = q.sentence.trim().split(Regex("\\s+"))
                        val blankIdx = kotlin.random.Random(seed + questionIndex)
                            .nextInt(tokens.size)
                        val originalToken = tokens[blankIdx]
                        val suffix = originalToken.takeLastWhile { it in ".,!?;:" }
                        val targetWord = originalToken.dropLast(suffix.length)
                        val masked = tokens.mapIndexed { i, word ->
                            if (i == blankIdx) "_____$suffix" else word
                        }.joinToString(" ")

                        val distractors = wordPool
                            .filter { !it.equals(targetWord, true) }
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

            var index by remember(rounds) { mutableIntStateOf(0) }
            var score by remember(rounds) { mutableIntStateOf(0) }
            var correctCount by remember(rounds) { mutableIntStateOf(0) }
            var mistakes by remember(rounds) { mutableIntStateOf(0) }
            var combo by remember(rounds) { mutableIntStateOf(0) }
            var finished by remember(rounds) { mutableStateOf(false) }
            var confettiTrigger by remember(rounds) { mutableIntStateOf(0) }
            var shakeTrigger by remember(rounds) { mutableIntStateOf(0) }

            var chosenWord by remember(rounds, index) { mutableStateOf<String?>(null) }
            var hiddenOptions by remember(rounds, index) { mutableStateOf(setOf<String>()) }

            LaunchedEffect(finished) {
                if (finished && rounds.isNotEmpty()) {
                    val stars = when {
                        correctCount >= rounds.size && mistakes <= 1 -> 3
                        correctCount >= (rounds.size - 2).coerceAtLeast(1) -> 2
                        else -> 1
                    }
                    confettiTrigger++
                    onPlaySfx(GplSfx.LEVEL_WIN)
                    onRecordResult(level, score, stars, correctCount, mistakes)
                    if (level >= 2 && activity != null) {
                        GPLAdsManager.showInterstitialIfReady(activity)
                    }
                }
            }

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
                            Column {
                                Text("Susun Kalimat • Level $level", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                GplAnimatedScoreComboPill(score = score, combo = combo)
                            }
                            OutlinedButton(onClick = { activeLevel = null }) { Text("Level") }
                        }
                        Spacer(Modifier.height(8.dp))
                        GplAnimatedProgressBar(
                            progress = if (rounds.isEmpty()) 0f else (index + 1f) / rounds.size.toFloat()
                        )
                    }
                }

                if (finished || rounds.isEmpty()) {
                    val stars = when {
                        correctCount >= rounds.size && mistakes <= 1 -> 3
                        correctCount >= (rounds.size - 2).coerceAtLeast(1) -> 2
                        else -> 1
                    }
                    val xpReward = 40 + stars * 15
                    val coinReward = 12 + stars * 6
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
                                    Text("✨", style = MaterialTheme.typography.displaySmall)
                                    Text("Level $level Selesai!", style = MaterialTheme.typography.headlineSmall)
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        repeat(3) { s ->
                                            Icon(
                                                Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = if (s < stars) gplColors.gold else gplColors.border,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("Skor: $score • Benar: $correctCount/${rounds.size}", style = MaterialTheme.typography.titleMedium, color = gplColors.gold)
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
                                                if (level < 10) {
                                                    seed = kotlin.random.Random.nextInt()
                                                    activeLevel = level + 1
                                                } else {
                                                    activeLevel = null
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = gplColors.navy, contentColor = Color.White),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(if (level < 4) "Level ${level + 1}" else "Daftar Level")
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
                                            Text("Kalimat ${index + 1}/${rounds.size}", style = MaterialTheme.typography.labelLarge, color = gplColors.gold)
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = gplColors.goldSoft
                                            ) {
                                                Text(
                                                    text = "✍️ Kalimat Pakpak",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.navy,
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
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(enabled = !locked) {
                                                        chosenWord = opt
                                                        if (isRight) {
                                                            combo++
                                                            correctCount++
                                                            score += 100 + combo * 20
                                                            onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                        } else {
                                                            combo = 0
                                                            mistakes++
                                                            shakeTrigger++
                                                            onPlaySfx(GplSfx.WRONG)
                                                        }
                                                    }
                                                    .testTag("sk_option_$optIdx")
                                            ) {
                                                Text(opt, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(14.dp))
                                            }
                                        }

                                        if (chosenWord == null) {
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val wrongs = item.options.filter { !it.equals(item.answerWord, true) && it !in hiddenOptions }
                                                            if (wrongs.isNotEmpty() && onSpendCoins(15, "Petunjuk Susun Kalimat")) {
                                                                hiddenOptions = hiddenOptions + wrongs.take(2)
                                                            } else {
                                                                notice = "Koin tidak cukup (butuh 15 koin)."
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Hint (15)")
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            if (onSpendCoins(25, "Auto-Isi Susun Kalimat")) {
                                                                chosenWord = item.answerWord
                                                                correctCount++
                                                                score += 75
                                                                onPlaySfx(GplSfx.CORRECT)
                                                            } else {
                                                                notice = "Koin tidak cukup (butuh 25 koin)."
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Isi (25)")
                                                }
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    if (rewardButtonEnabled && activity != null) {
                                                        GPLAdsManager.showRewarded(
                                                            activity = activity,
                                                            onRewardEarned = {
                                                                if (GPLRewardLimitManager.recordSuccessfulReward(context)) {
                                                                    rewardGateRevision++
                                                                    onEarnCoins(30, "Bonus Iklan Susun Kalimat")
                                                                    notice = "+30 Koin berhasil ditambahkan!"
                                                                }
                                                            },
                                                            onUnavailable = { notice = "Iklan hadiah belum siap." }
                                                        )
                                                    } else {
                                                        notice = rewardButtonStatus
                                                    }
                                                },
                                                enabled = rewardButtonEnabled,
                                                modifier = Modifier.fillMaxWidth().height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Iklan Berhadiah +30 Koin")
                                            }
                                            Text(
                                                text = rewardButtonStatus,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = gplColors.textSecondary
                                            )
                                        } else {
                                            val isAnswerRight = chosenWord.equals(item.answerWord, ignoreCase = true)
                                            val feedbackColor = if (isAnswerRight) gplColors.success else gplColors.error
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
                                                    color = feedbackColor,
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = {
                                                    if (index + 1 >= rounds.size) finished = true else index++
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = gplColors.navy, contentColor = Color.White),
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

            GplConfettiBurstOverlay(triggerKey = confettiTrigger)
        }

        notice?.let { msg ->
            LaunchedEffect(msg) {
                delay(2000)
                notice = null
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gplColors.navy,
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
