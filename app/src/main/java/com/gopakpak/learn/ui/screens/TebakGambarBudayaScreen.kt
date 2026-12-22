package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.R
import com.gopakpak.learn.audio.GplSfx
import com.gopakpak.learn.audio.GplVoiceClip
import com.gopakpak.learn.audio.GplVoiceOverCoordinator
import com.gopakpak.learn.audio.VoiceOverRequestItem
import com.gopakpak.learn.data.local.GplRepository
import com.gopakpak.learn.puzzle.PuzzleBitmapSlicer
import com.gopakpak.learn.puzzle.PuzzleThumbnailCache
import com.gopakpak.learn.ui.components.CoinActionTransactionGuard
import com.gopakpak.learn.ui.components.GplExitRoundConfirmDialog
import com.gopakpak.learn.ui.components.GplAnimatedProgressBar
import com.gopakpak.learn.ui.components.GplAnimatedScoreComboPill
import com.gopakpak.learn.ui.components.GplCenteredContainer
import com.gopakpak.learn.ui.components.GplConfettiBurstOverlay
import com.gopakpak.learn.ui.components.GplGameProgressSummaryPill
import com.gopakpak.learn.ui.components.GplNoticeToast
import com.gopakpak.learn.ui.components.GplRewardBannerPill
import com.gopakpak.learn.ui.components.GplShakeContainer
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.components.MutableLongBookmark
import com.gopakpak.learn.ui.components.intSetSaver
import com.gopakpak.learn.ui.components.longBookmarkSaver
import com.gopakpak.learn.ui.components.rememberIsForeground
import com.gopakpak.learn.ui.components.stringSetSaver
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.delay

private data class BudayaImageQuestion(
    val level: Int,
    @param:DrawableRes val imageRes: Int,
    val question: String,
    val answer: String,
    val options: List<String>,
    val fact: String
)

private val budayaImageBank: List<BudayaImageQuestion> = listOf(
    // LEVEL 1: Pengenalan Budaya Pakpak
    BudayaImageQuestion(
        level = 1,
        imageRes = R.drawable.img_budaya_sopo_mbelin,
        question = "Apa nama rumah adat tradisional masyarakat Pakpak pada gambar ini?",
        answer = "Sopo Mbelin",
        options = listOf("Sopo Mbelin", "Rabi Munduk", "Mejan", "Kalondang"),
        fact = "Sopo Mbelin berarti 'rumah besar' dan berfungsi sebagai balai musyawarah (runggu) serta identitas arsitektur Pakpak."
    ),
    BudayaImageQuestion(
        level = 1,
        imageRes = R.drawable.img_budaya_pelleng,
        question = "Makanan khas Pakpak berbahan nasi berbumbu kuning dan rempah ini disebut?",
        answer = "Pelleng",
        options = listOf("Pelleng", "Ikan Binennem", "Nditak Ndiraburen", "Ginaru Pote"),
        fact = "Pelleng disajikan pada momen penting adat Pakpak seperti merantau, membuka ladang, atau upacara syukur."
    ),
    BudayaImageQuestion(
        level = 1,
        imageRes = R.drawable.img_budaya_kalondang,
        question = "Alat musik pukul kayu tradisional Pakpak pada gambar ini bernama?",
        answer = "Kalondang",
        options = listOf("Kalondang", "Merapi-api", "Bulang-bulang", "Lapihen"),
        fact = "Kalondang dan Gung dimainkan bersama untuk mengiringi tarian tradisional seperti Tatak Mamuro."
    ),
    BudayaImageQuestion(
        level = 1,
        imageRes = R.drawable.img_budaya_mejan,
        question = "Pahatan batu bersejarah peninggalan leluhur Pakpak pada gambar disebut?",
        answer = "Mejan",
        options = listOf("Mejan", "Binangun", "Kuta", "Oles"),
        fact = "Mejan adalah peninggalan arkeologis Pakpak berupa patung batu yang melambangkan penghormatan terhadap tokoh adat."
    ),

    // LEVEL 2: Busana dan Alat Musik
    BudayaImageQuestion(
        level = 2,
        imageRes = R.drawable.img_budaya_oles,
        question = "Kain tenun tradisional yang menjadi perlengkapan utama busana adat Pakpak disebut?",
        answer = "Oles",
        options = listOf("Oles", "Nakan Pagit", "Gung", "Binangun"),
        fact = "Oles merupakan kain adat Pakpak yang dipadukan bersama baju Merapi-api, kalung Borgot, dan hiasan kepala Saong."
    ),
    BudayaImageQuestion(
        level = 2,
        imageRes = R.drawable.img_budaya_busana_pakpak,
        question = "Baju tradisional hitam berhias keemasan pada busana adat Pakpak bernama?",
        answer = "Merapi-api",
        options = listOf("Merapi-api", "Cina Tuyung", "Merdohom", "Pinapah"),
        fact = "Merapi-api berpadu dengan Bulang-bulang, Rante Abak, dan Borgot sebagai simbol wibawa budaya Pakpak."
    ),
    BudayaImageQuestion(
        level = 2,
        imageRes = R.drawable.img_budaya_gung,
        question = "Alat musik gong perunggu gantung dalam iringan musik tradisional Pakpak disebut?",
        answer = "Gung",
        options = listOf("Gung", "Tongket", "Rabi Munduk", "Lapihen"),
        fact = "Gung dimainkan bersama Kalondang untuk mengiringi tarian tradisional Pakpak seperti Tatak Mamuro."
    ),

    // LEVEL 3: Ornamen dan Kearifan Adat
    BudayaImageQuestion(
        level = 3,
        imageRes = R.drawable.img_budaya_gerga_beraspati,
        question = "Ornamen cicak pada ukiran rumah adat Pakpak yang dikenal sebagai simbol perlindungan disebut?",
        answer = "Gerga Beraspati",
        options = listOf("Gerga Beraspati", "Gerga Nengger", "Gerga Parsalimbat", "Gerga Perbunga Koning"),
        fact = "Gerga Beraspati merupakan salah satu ornamen dalam ragam hias rumah adat Pakpak."
    ),
    BudayaImageQuestion(
        level = 3,
        imageRes = R.drawable.img_budaya_borgot,
        question = "Nama aksesori kalung pada busana adat Pakpak ini adalah?",
        answer = "Borgot",
        options = listOf("Borgot", "Merbayo", "Runggu", "Menanda Tahun"),
        fact = "Borgot bersama Saong, Leppa-leppa, dan Rempu Riar menjadi bagian perlengkapan busana adat Pakpak."
    ),
    BudayaImageQuestion(
        level = 3,
        imageRes = R.drawable.img_budaya_runggu,
        question = "Kegiatan musyawarah adat bersama masyarakat Pakpak disebut?",
        answer = "Runggu",
        options = listOf("Runggu", "Meniktik", "Merburu", "Ginustung"),
        fact = "Dalam Runggu, unsur Sulang Silima duduk bersama untuk mencapai mufakat adat."
    )
)

internal fun calculateTebakGambarStars(
    correctCount: Int,
    minToPass: Int = 2,
    totalQuestions: Int = 3
): Int {
    if (correctCount < minToPass || totalQuestions <= 0) return 0
    return if (totalQuestions >= 4) {
        when {
            correctCount >= totalQuestions -> 3
            correctCount >= totalQuestions - 1 -> 2
            else -> 1
        }
    } else {
        correctCount.coerceIn(1, 3)
    }
}

@Composable
fun TebakGambarBudayaScreen(
    uiState: GplUiState,
    onPlaySfx: (GplSfx) -> Unit,
    onEarnCoins: (Int, String) -> Unit = { _, _ -> },
    onSpendCoins: suspend (Int, String) -> Boolean,
    onRecordResult: (level: Int, score: Int, stars: Int, correctCount: Int, mistakes: Int, passed: Boolean) -> Unit,
    onExitToHub: () -> Unit,
    voiceOver: GplVoiceOverCoordinator? = null
) {
    val gplColors = LocalGplColors.current
    val scope = rememberCoroutineScope()

    val gameSummary = uiState.gameSummaries["tebak_gambar"]
    val unlockedLevel = (gameSummary?.unlockedLevel ?: 1).coerceIn(1, 3)
    var activeLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    var replaySeed by rememberSaveable { mutableIntStateOf(kotlin.random.Random.nextInt()) }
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
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = gplColors.navy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("🖼️ Tebak Gambar Budaya", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Kisi penutup gambar terbuka perlahan — tebak warisan budaya Pakpak secepat mungkin untuk bonus poin!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                                Spacer(Modifier.height(10.dp))
                                GplGameProgressSummaryPill(
                                    unlockedLevel = unlockedLevel,
                                    maxLevel = 3,
                                    bestScore = gameSummary?.bestScore ?: 0
                                )
                            }
                        }
                    }
                }

                items(3, key = { it + 1 }) { idx ->
                    val level = idx + 1
                    val title = when (level) {
                        1 -> "Ikon Budaya Pakpak"
                        2 -> "Busana & Alat Musik"
                        else -> "Ornamen & Kearifan"
                    }
                    val levelQuestionCount = remember(level) {
                        budayaImageBank.count { it.level == level }
                    }
                    val unlocked = level <= unlockedLevel
                    val completedKey = GplRepository.bonusGameLevelKey("tebak_gambar", level)
                    val completed = (completedKey in uiState.completedContentKeys) || (level < unlockedLevel)
                    GplCenteredContainer {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (unlocked) gplColors.surface else gplColors.surfaceAlt
                            ),
                            border = BorderStroke(
                                1.2.dp,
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
                                    replaySeed = kotlin.random.Random.nextInt()
                                    activeLevel = level
                                }
                                .testTag("tg_level_$level")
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
                                        text = if (completed) "Level $level • $title ✓" else "Level $level • $title",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (completed) gplColors.success else gplColors.textPrimary
                                    )
                                    Text("$levelQuestionCount Soal Gambar Misteri + Fakta Budaya", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
                                }
                                if (unlocked) {
                                    Button(
                                        onClick = {
                                            onPlaySfx(GplSfx.TAP)
                                            replaySeed = kotlin.random.Random.nextInt()
                                            activeLevel = level
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = gplColors.actionContainer,
                                            contentColor = gplColors.onActionContainer
                                        ),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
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

                item {
                    GplCenteredContainer {
                        GameDevelopmentNote()
                    }
                }
            }
        } else {
            val level = activeLevel ?: return@Box
            val questions = remember(level, replaySeed) {
                budayaImageBank.filter { it.level == level }
                    .shuffled(kotlin.random.Random(replaySeed))
                    .mapIndexed { index, q ->
                        q.copy(
                            options = q.options.shuffled(
                                kotlin.random.Random(replaySeed + index + 1000)
                            )
                        )
                    }
            }
            var roundIdx by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var score by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var combo by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var correctCount by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var mistakes by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var finished by rememberSaveable(level, replaySeed) { mutableStateOf(false) }
            var resultRecorded by rememberSaveable(level, replaySeed) { mutableStateOf(false) }
            var freePeekUsed by rememberSaveable(level, replaySeed) { mutableStateOf(false) }
            var confettiTrigger by remember(level, replaySeed) { mutableIntStateOf(0) }
            var shakeTrigger by remember(level, replaySeed) { mutableIntStateOf(0) }

            var chosenOption by rememberSaveable(level, replaySeed, roundIdx) { mutableStateOf<String?>(null) }
            var hiddenOptions by rememberSaveable(level, replaySeed, roundIdx, stateSaver = stringSetSaver()) {
                mutableStateOf(setOf<String>())
            }
            var revealedTiles by rememberSaveable(level, replaySeed, roundIdx, stateSaver = intSetSaver()) {
                mutableStateOf(listOf(4, 1).toSet())
            }
            val hintGuard = remember(level, replaySeed, roundIdx) { CoinActionTransactionGuard() }
            val hintInFlight by hintGuard.isInFlight.collectAsState()
            var showExitConfirm by rememberSaveable(level, replaySeed) { mutableStateOf(false) }

            val arenaKey = "tg:$level:$replaySeed"
            val initialBestScore = remember(arenaKey) { gameSummary?.bestScore ?: 0 }

            DisposableEffect(arenaKey, voiceOver) {
                voiceOver?.enterArena(arenaKey, finished)
                onDispose { voiceOver?.suspendArena(arenaKey) }
            }
            LaunchedEffect(arenaKey, finished, voiceOver) {
                voiceOver?.updateArenaFinished(arenaKey, finished)
            }
            LaunchedEffect(arenaKey, questions.size, finished, voiceOver) {
                if (questions.isNotEmpty() && !finished) {
                    voiceOver?.trigger(arenaKey, GplVoiceClip.TG_START, dedupKey = "start")
                }
            }

            val hasActiveProgress = !finished && questions.isNotEmpty() && (
                roundIdx > 0 ||
                    correctCount > 0 ||
                    mistakes > 0 ||
                    chosenOption != null ||
                    hiddenOptions.isNotEmpty() ||
                    freePeekUsed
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

            val isForeground = rememberIsForeground()
            val revealBookmark = rememberSaveable(level, replaySeed, roundIdx, saver = longBookmarkSaver()) {
                MutableLongBookmark(1_350L)
            }

            LaunchedEffect(level, replaySeed, roundIdx, chosenOption, finished, isForeground) {
                if (!finished && chosenOption == null && isForeground) {
                    val revealOrder = listOf(0, 8, 2, 6, 3, 5, 7)
                    val stepMs = 270L
                    for (tile in revealOrder) {
                        if (chosenOption != null) break
                        if (tile in revealedTiles) continue
                        if (revealBookmark.value <= 0L) {
                            revealBookmark.value = 1_350L
                        }
                        while (revealBookmark.value > 0L && chosenOption == null) {
                            val tick = minOf(stepMs, revealBookmark.value)
                            delay(tick)
                            if (chosenOption == null) {
                                revealBookmark.value = (revealBookmark.value - tick).coerceAtLeast(0L)
                            }
                        }
                        if (chosenOption == null && revealBookmark.value <= 0L) {
                            revealedTiles = revealedTiles + tile
                            revealBookmark.value = 1_350L
                        }
                    }
                }
            }

            LaunchedEffect(finished, level, replaySeed) {
                if (finished && questions.isNotEmpty() && !resultRecorded) {
                    resultRecorded = true
                    val minToPass = ((questions.size + 1) / 2).coerceAtLeast(2)
                    val passed = correctCount >= minToPass
                    val stars = calculateTebakGambarStars(correctCount, minToPass, questions.size)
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

            LaunchedEffect(level, replaySeed, roundIdx, finished) {
                arenaListState.scrollToItem(0)
            }

            LazyColumn(
                state = arenaListState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tg_arena_list")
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
                                    "Tebak Gambar • Level $level",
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
                            progress = if (questions.isEmpty()) 0f else (roundIdx + 1f) / questions.size.toFloat()
                        )
                    }
                }

                if (finished || questions.isEmpty()) {
                    val minToPass = ((questions.size + 1) / 2).coerceAtLeast(2)
                    val passed = questions.isNotEmpty() && correctCount >= minToPass
                    val stars = if (questions.isNotEmpty()) calculateTebakGambarStars(correctCount, minToPass, questions.size) else 0
                    val xpReward = if (passed) 40 + stars * 15 else 15
                    val coinReward = if (passed) 12 + stars * 6 else 3
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(1.5.dp, gplColors.gold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tg_result_card")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                ) {
                                    Text(if (passed) "🏆" else "💪", style = MaterialTheme.typography.displaySmall)
                                    Text(
                                        text = if (passed) "Level $level Selesai!" else "Belum Tuntas — Coba Lagi!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    GplStarRatingRow(stars = stars, starSize = 32.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Skor: $score • Benar: $correctCount/${questions.size}", style = MaterialTheme.typography.titleMedium, color = gplColors.brandAccent)
                                    Spacer(Modifier.height(8.dp))
                                    GplRewardBannerPill(xp = xpReward, coins = coinReward)
                                    Spacer(Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { replaySeed = kotlin.random.Random.nextInt() }, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Main Lagi")
                                        }
                                        Button(
                                            onClick = {
                                                if (passed && level < 3) {
                                                    replaySeed = kotlin.random.Random.nextInt()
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
                                            Text(if (passed && level < 3) "Level ${level + 1}" else "Daftar Level")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val q = questions[roundIdx]
                    item {
                        GplCenteredContainer {
                            GplShakeContainer(shakeKey = shakeTrigger) {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                    border = BorderStroke(1.2.dp, gplColors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Gambar ${roundIdx + 1}/${questions.size}", style = MaterialTheme.typography.labelLarge, color = gplColors.brandAccent)
                                            val hiddenCount = (9 - revealedTiles.size).coerceAtLeast(0)
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = gplColors.goldSoft
                                            ) {
                                                Text(
                                                    text = if (chosenOption != null || hiddenCount == 0) "Gambar Terbuka" else "Bonus Cepat +${hiddenCount * 15}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.onGoldSoft,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(4f / 3f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(gplColors.navy)
                                        ) {
                                            val resources = LocalResources.current
                                            val stageBitmap by produceState<ImageBitmap?>(
                                                initialValue = PuzzleThumbnailCache.get("stage:${q.imageRes}:800"),
                                                key1 = q.imageRes
                                            ) {
                                                value = PuzzleBitmapSlicer.loadDrawableStageImage(
                                                    resources = resources,
                                                    imageRes = q.imageRes,
                                                    maxTargetPx = 800
                                                )
                                            }
                                            val nextQuestionRes = questions.getOrNull(roundIdx + 1)?.imageRes
                                            LaunchedEffect(nextQuestionRes) {
                                                if (nextQuestionRes != null) {
                                                    PuzzleBitmapSlicer.loadDrawableStageImage(
                                                        resources = resources,
                                                        imageRes = nextQuestionRes,
                                                        maxTargetPx = 800
                                                    )
                                                }
                                            }
                                            stageBitmap?.let { bmp ->
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = "Ilustrasi budaya Pakpak",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            if (chosenOption == null) {
                                                Column(modifier = Modifier.fillMaxSize()) {
                                                    for (row in 0..2) {
                                                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                            for (col in 0..2) {
                                                                val cellIdx = row * 3 + col
                                                                val isOpen = cellIdx in revealedTiles
                                                                val tileAlpha by animateFloatAsState(
                                                                    targetValue = if (isOpen) 0f else 0.94f,
                                                                    animationSpec = tween(380),
                                                                    label = "shutter_$cellIdx"
                                                                )
                                                                Box(
                                                                    contentAlignment = Alignment.Center,
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .fillMaxSize()
                                                                        .alpha(tileAlpha)
                                                                        .background(
                                                                            if ((row + col) % 2 == 0) gplColors.navy else gplColors.navyElevated
                                                                        )
                                                                ) {
                                                                    if (!isOpen) {
                                                                        Text(
                                                                            text = "?",
                                                                            style = MaterialTheme.typography.titleMedium,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = gplColors.gold.copy(alpha = 0.7f)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = q.question,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = gplColors.textPrimary
                                        )
                                        Spacer(Modifier.height(12.dp))

                                        q.options.forEachIndexed { optIdx, opt ->
                                            if (opt in hiddenOptions) return@forEachIndexed
                                            val locked = chosenOption != null
                                            val isRight = opt == q.answer
                                            val isSelected = opt == chosenOption
                                            val bg = when {
                                                !locked -> gplColors.surfaceAlt
                                                isRight -> gplColors.success.copy(alpha = 0.16f)
                                                isSelected -> gplColors.error.copy(alpha = 0.16f)
                                                else -> gplColors.surfaceAlt
                                            }
                                            val borderColor = when {
                                                !locked -> gplColors.border
                                                isRight -> gplColors.success
                                                isSelected -> gplColors.error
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
                                                        val unrevealedCount = (9 - revealedTiles.size).coerceAtLeast(0)
                                                        chosenOption = opt
                                                        revealedTiles = (0..8).toSet()
                                                        if (isRight) {
                                                            combo++
                                                            correctCount++
                                                            val speedBonus = unrevealedCount * 15
                                                            score += 110 + combo * 20 + speedBonus
                                                            onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                            voiceOver?.trigger(
                                                                arenaKey = arenaKey,
                                                                clip = if (combo >= 3) GplVoiceClip.COMMON_PRAISE_COMBO else GplVoiceClip.correctVariant(roundIdx + score)
                                                            )
                                                        } else {
                                                            combo = 0
                                                            mistakes++
                                                            shakeTrigger++
                                                            onPlaySfx(GplSfx.WRONG)
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.wrongVariant(roundIdx + mistakes))
                                                        }
                                                    }
                                                    .testTag("tg_option_$optIdx")
                                            ) {
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = gplColors.textPrimary,
                                                    modifier = Modifier.padding(14.dp)
                                                )
                                            }
                                        }

                                        if (chosenOption == null) {
                                            val allRevealed = revealedTiles.size >= 9
                                            val fiftyFiftyUsed = hiddenOptions.isNotEmpty()
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    enabled = !allRevealed && !hintInFlight,
                                                    onClick = {
                                                        if (hintInFlight || chosenOption != null) return@OutlinedButton
                                                        val closed = (0..8).filter { it !in revealedTiles }
                                                        if (closed.isEmpty()) {
                                                            notice = "Semua kisi gambar sudah terbuka!"
                                                            return@OutlinedButton
                                                        }
                                                        val snapLevel = level
                                                        val snapSeed = replaySeed
                                                        val snapRoundIdx = roundIdx
                                                        val cost = if (!freePeekUsed) 0 else 10
                                                        hintGuard.launchExclusive(
                                                            scope = scope,
                                                            onFailure = {
                                                                notice = "Transaksi koin gagal diproses."
                                                            }
                                                        ) {
                                                            val ok = cost == 0 || onSpendCoins(cost, "Buka Kisi Tebak Gambar")
                                                            if (!ok) {
                                                                notice = "Koin tidak cukup (butuh 10 koin)."
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                                return@launchExclusive
                                                            }
                                                            val currentClosed = (0..8).filter { it !in revealedTiles }
                                                            val stillValid = activeLevel == snapLevel &&
                                                                replaySeed == snapSeed &&
                                                                roundIdx == snapRoundIdx &&
                                                                !finished &&
                                                                chosenOption == null &&
                                                                currentClosed.isNotEmpty()
                                                            if (!stillValid) {
                                                                if (cost > 0) {
                                                                    onEarnCoins(cost, "Pengembalian Kisi Tebak Gambar")
                                                                    notice = "Soal berubah saat memproses bantuan. Koin dikembalikan."
                                                                }
                                                                return@launchExclusive
                                                            }
                                                            freePeekUsed = true
                                                            revealedTiles = revealedTiles + currentClosed.shuffled().take(3)
                                                            onPlaySfx(GplSfx.TAP)
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.TG_PEEK_USED)
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("tg_peek_btn")
                                                ) {
                                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        when {
                                                            allRevealed -> "Kisi Terbuka"
                                                            !freePeekUsed -> "Buka Kisi Gratis"
                                                            else -> "Buka (10)"
                                                        }
                                                    )
                                                }
                                                OutlinedButton(
                                                    enabled = !fiftyFiftyUsed && !hintInFlight,
                                                    onClick = {
                                                        if (hintInFlight || chosenOption != null) return@OutlinedButton
                                                        if (hiddenOptions.isNotEmpty()) {
                                                            notice = "50:50 sudah digunakan untuk gambar ini."
                                                            return@OutlinedButton
                                                        }
                                                        val wrongs = q.options.filter { it != q.answer && it !in hiddenOptions }
                                                        if (wrongs.isEmpty()) {
                                                            notice = "Tidak ada opsi salah tersisa."
                                                            return@OutlinedButton
                                                        }
                                                        val snapLevel = level
                                                        val snapSeed = replaySeed
                                                        val snapRoundIdx = roundIdx
                                                        hintGuard.launchExclusive(
                                                            scope = scope,
                                                            onFailure = {
                                                                notice = "Transaksi koin gagal diproses."
                                                            }
                                                        ) {
                                                            val ok = onSpendCoins(15, "Hint 50:50 Tebak Gambar")
                                                            if (!ok) {
                                                                notice = "Koin tidak cukup (butuh 15 koin)."
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                                return@launchExclusive
                                                            }
                                                            val stillValid = activeLevel == snapLevel &&
                                                                replaySeed == snapSeed &&
                                                                roundIdx == snapRoundIdx &&
                                                                !finished &&
                                                                chosenOption == null &&
                                                                hiddenOptions.isEmpty()
                                                            if (!stillValid) {
                                                                onEarnCoins(15, "Pengembalian 50:50 Tebak Gambar")
                                                                notice = "Soal berubah saat memproses 50:50. Koin dikembalikan."
                                                                return@launchExclusive
                                                            }
                                                            hiddenOptions = hiddenOptions + wrongs.take(2)
                                                            onPlaySfx(GplSfx.TAP)
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_HINT_USED, dedupKey = "tg_hint_r$snapRoundIdx")
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("tg_fifty_fifty_btn")
                                                ) {
                                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (fiftyFiftyUsed) "50:50 Terpakai" else "50:50 (15)")
                                                }
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = chosenOption != null,
                                            enter = fadeIn(),
                                            exit = fadeOut()
                                        ) {
                                            val isRight = chosenOption == q.answer
                                            val fbColor = if (isRight) gplColors.success else gplColors.error
                                            val feedbackRequester = remember { BringIntoViewRequester() }
                                            LaunchedEffect(roundIdx, chosenOption) {
                                                delay(120)
                                                feedbackRequester.bringIntoView()
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .bringIntoViewRequester(feedbackRequester)
                                            ) {
                                                Spacer(Modifier.height(12.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = fbColor.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, fbColor.copy(alpha = 0.5f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(
                                                            text = if (isRight) "Tepat! ${q.answer}" else "Jawaban benar: ${q.answer}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = fbColor
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = q.fact,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = gplColors.textPrimary
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                Button(
                                                    onClick = {
                                                        if (roundIdx + 1 >= questions.size) {
                                                            finished = true
                                                        } else {
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_NEXT_CHALLENGE)
                                                            roundIdx++
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = gplColors.actionContainer,
                                                        contentColor = gplColors.onActionContainer
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("tg_next_button")
                                                ) {
                                                    Text(if (roundIdx + 1 >= questions.size) "Lihat Hasil" else "Gambar Berikutnya")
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
                    message = "Kamu sudah berada di gambar ${roundIdx + 1}/${questions.size}. Jika keluar sekarang, progres ronde ini akan direset.",
                    onConfirmLeave = {
                        showExitConfirm = false
                        voiceOver?.exitArena(arenaKey)
                        activeLevel = null
                    },
                    onDismissStay = { showExitConfirm = false }
                )
            }
        }

        GplNoticeToast(
            message = notice,
            testTag = "tg_notice_banner",
            onDismiss = { notice = null },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
