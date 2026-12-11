package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.CocokkanKataData
import com.gopakpak.learn.CocokkanKataDeckManager
import com.gopakpak.learn.GPLAdsManager
import com.gopakpak.learn.GPLRewardLimitManager
import com.gopakpak.learn.QuizPair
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
import kotlin.random.Random

@Composable
fun CocokkanKataScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit,
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, matchedPairs: Int, mistakes: Int) -> Unit,
    onExitToHub: () -> Unit
) {
    val gplColors = LocalGplColors.current
    val context = LocalContext.current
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

    val unlockedLevel = (uiState.gameSummaries["cocokkan_kata"]?.unlockedLevel ?: 1).coerceIn(1, 10)
    var activeLevel by remember { mutableStateOf<Int?>(null) }
    var seed by remember { mutableIntStateOf(Random.nextInt()) }
    var notice by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeLevel != null) {
            activeLevel = null
        } else {
            onExitToHub()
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
                            }
                        }
                    }
                }

                items(10) { idx ->
                    val level = idx + 1
                    val pairCount = when (level) {
                        1 -> 4
                        2 -> 5
                        3 -> 6
                        else -> 8
                    }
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
                                Column {
                                    Text("Level $level", style = MaterialTheme.typography.titleMedium, color = gplColors.textPrimary)
                                    Text("$pairCount Pasangan Kosakata", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            seed = Random.nextInt()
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
            val pairCount = when (level) {
                1 -> 4
                2 -> 5
                3 -> 6
                else -> 8
            }
            val deck: List<QuizPair> = remember(level, seed) {
                val picked = CocokkanKataDeckManager.select(context, CocokkanKataData.pairs, pairCount, Random(seed + 100))
                if (picked.size == pairCount) picked
                else CocokkanKataData.pairs.shuffled(Random(seed + 200)).take(pairCount)
            }
            val rightShuffled: List<QuizPair> = remember(deck, seed) { deck.shuffled(Random(seed + 300)) }

            var previewLeft by remember(deck) { mutableIntStateOf(3) }
            var matchedKeys by remember(deck) { mutableStateOf(setOf<String>()) }
            var selectedLeft by remember(deck) { mutableStateOf<QuizPair?>(null) }
            var wrongPair by remember(deck) { mutableStateOf<Pair<String, String>?>(null) }
            var hintedKey by remember(deck) { mutableStateOf<String?>(null) }
            var mistakes by remember(deck) { mutableIntStateOf(0) }
            var combo by remember(deck) { mutableIntStateOf(0) }
            var score by remember(deck) { mutableIntStateOf(0) }
            var finished by remember(deck) { mutableStateOf(false) }
            var confettiTrigger by remember(deck) { mutableIntStateOf(0) }
            var shakeTrigger by remember(deck) { mutableIntStateOf(0) }

            LaunchedEffect(deck) {
                while (previewLeft > 0) {
                    delay(1000)
                    previewLeft--
                }
            }

            LaunchedEffect(wrongPair) {
                if (wrongPair != null) {
                    delay(650)
                    wrongPair = null
                }
            }

            LaunchedEffect(matchedKeys.size) {
                if (deck.isNotEmpty() && matchedKeys.size == deck.size && !finished) {
                    finished = true
                    confettiTrigger++
                    val stars = when {
                        mistakes == 0 -> 3
                        mistakes <= 2 -> 2
                        else -> 1
                    }
                    onPlaySfx(GplSfx.LEVEL_WIN)
                    onRecordResult(level, score, stars, deck.size, mistakes)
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
                                Text("Cocokkan Kata • Level $level", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                GplAnimatedScoreComboPill(score = score, combo = combo)
                            }
                            OutlinedButton(onClick = { activeLevel = null }) { Text("Level") }
                        }
                        Spacer(Modifier.height(8.dp))
                        GplAnimatedProgressBar(
                            progress = if (deck.isEmpty()) 0f else matchedKeys.size.toFloat() / deck.size.toFloat()
                        )
                    }
                }

                if (previewLeft > 0) {
                    item {
                        GplCenteredContainer {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = gplColors.goldSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "👀 Mode Pratinjau Memori ($previewLeft dtk) — Ingat posisinya!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = gplColors.navy,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                } else if (!finished && selectedLeft != null) {
                    item {
                        GplCenteredContainer {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = gplColors.goldSoft,
                                border = BorderStroke(1.dp, gplColors.gold.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Dipilih: \"${selectedLeft?.pakpak}\" — ketuk padanan Indonesianya di kanan.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = gplColors.navy,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                if (finished) {
                    val stars = when {
                        mistakes == 0 -> 3
                        mistakes <= 2 -> 2
                        else -> 1
                    }
                    val xpReward = 35 + stars * 15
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
                                    Text("🎊", style = MaterialTheme.typography.displaySmall)
                                    Text("Semua Pasangan Cocok!", style = MaterialTheme.typography.headlineSmall)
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
                                    Text("Skor Akhir: $score", style = MaterialTheme.typography.titleMedium, color = gplColors.gold)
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
                                                if (level < 4) {
                                                    seed = Random.nextInt()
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
                    item {
                        GplCenteredContainer {
                            GplShakeContainer(shakeKey = shakeTrigger) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Pakpak", style = MaterialTheme.typography.labelLarge, color = gplColors.gold)
                                        deck.forEachIndexed { idx, pair ->
                                            val isMatched = pair.pakpak in matchedKeys
                                            val isSelected = selectedLeft?.pakpak == pair.pakpak
                                            val isHinted = hintedKey == pair.pakpak
                                            val isWrong = wrongPair?.first == pair.pakpak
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
                                                    selectedLeft = pair
                                                }
                                            )
                                        }
                                    }

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Indonesia", style = MaterialTheme.typography.labelLarge, color = gplColors.gold)
                                        val displayRight = if (previewLeft > 0) deck else rightShuffled
                                        displayRight.forEachIndexed { idx, pair ->
                                            val isMatched = pair.pakpak in matchedKeys
                                            val isHinted = hintedKey == pair.pakpak
                                            val isWrong = wrongPair?.second == pair.indonesia
                                            MatchTileCard(
                                                text = pair.indonesia,
                                                isMatched = isMatched,
                                                isSelected = isHinted,
                                                isWrong = isWrong,
                                                enabled = previewLeft == 0 && !isMatched,
                                                tag = "ck_right_$idx",
                                                onClick = {
                                                    val left = selectedLeft
                                                    if (left == null) {
                                                        notice = "Pilih kata Pakpak di sebelah kiri terlebih dahulu."
                                                        return@MatchTileCard
                                                    }
                                                    if (left.pakpak == pair.pakpak) {
                                                        matchedKeys = matchedKeys + left.pakpak
                                                        selectedLeft = null
                                                        hintedKey = null
                                                        combo++
                                                        score += 100 + combo * 25
                                                        onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                    } else {
                                                        mistakes++
                                                        combo = 0
                                                        shakeTrigger++
                                                        wrongPair = left.pakpak to pair.indonesia
                                                        selectedLeft = null
                                                        onPlaySfx(GplSfx.WRONG)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val nextUnmatched = deck.firstOrNull { it.pakpak !in matchedKeys }
                                            if (nextUnmatched != null && onSpendCoins(20, "Petunjuk Cocokkan Kata")) {
                                                hintedKey = nextUnmatched.pakpak
                                                selectedLeft = nextUnmatched
                                            } else {
                                                notice = "Koin tidak cukup (butuh 20 koin)."
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hint (20)")
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val nextUnmatched = deck.firstOrNull { it.pakpak !in matchedKeys }
                                            if (nextUnmatched != null && onSpendCoins(30, "Auto-Match Cocokkan Kata")) {
                                                matchedKeys = matchedKeys + nextUnmatched.pakpak
                                                selectedLeft = null
                                                hintedKey = null
                                                score += 80
                                                onPlaySfx(GplSfx.CORRECT)
                                            } else {
                                                notice = "Koin tidak cukup (butuh 30 koin)."
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto (30)")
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
                                                    onEarnCoins(30, "Bonus Iklan Cocokkan Kata")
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
                        }
                    }
                }
            }

            GplConfettiBurstOverlay(triggerKey = confettiTrigger)
        }

        notice?.let { msg ->
            LaunchedEffect(msg) {
                delay(2200)
                notice = null
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gplColors.navy,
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
    val scale by animateFloatAsState(
        targetValue = when {
            isSelected -> 1.03f
            isMatched -> 0.98f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "match_tile_scale"
    )
    val bg = when {
        isMatched -> gplColors.success.copy(alpha = 0.16f)
        isWrong -> gplColors.error.copy(alpha = 0.18f)
        isSelected -> gplColors.goldSoft
        else -> gplColors.surface
    }
    val border = when {
        isMatched -> gplColors.success
        isWrong -> gplColors.error
        isSelected -> gplColors.gold
        else -> gplColors.border
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (isSelected || isMatched) 1.6.dp else 1.2.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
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
                maxLines = 2,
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
