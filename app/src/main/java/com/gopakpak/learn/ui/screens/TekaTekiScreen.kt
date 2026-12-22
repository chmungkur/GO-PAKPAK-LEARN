package com.gopakpak.learn.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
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
import com.gopakpak.learn.ui.components.GplNoticeToast
import com.gopakpak.learn.ui.components.GplRewardBannerPill
import com.gopakpak.learn.ui.components.GplShakeContainer
import com.gopakpak.learn.ui.components.GplStarRatingRow
import com.gopakpak.learn.ui.components.stringSetSaver
import com.gopakpak.learn.ui.theme.LocalGplColors
import com.gopakpak.learn.ui.viewmodel.GplUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PakpakRiddle(
    val level: Int,
    val category: String,
    val clue1: String,
    val clue2: String,
    val clue3: String,
    val answer: String,
    val options: List<String>,
    val explanation: String
)

private val tekaTekiBank: List<PakpakRiddle> = listOf(
    // Level 1: Alam, Hewan & Kehidupan Sehari-hari
    PakpakRiddle(
        level = 1,
        category = "Alam & Lingkungan",
        clue1 = "Aku mengalir jernih di tanah Pakpak dan menjadi tempat Bapa meridi (mandi).",
        clue2 = "Dalam kalimat Pakpak ada ungkapan: 'Bapa meridi mi lae mbelen.'",
        clue3 = "Awalanku huruf L dan bermakna sungai dalam bahasa Pakpak.",
        answer = "Lae",
        options = listOf("Lae", "Delleng", "Api", "Kuta"),
        explanation = "Dalam bahasa Pakpak, 'lae' berarti air atau sungai, sedangkan 'lae mbelen' berarti sungai besar."
    ),
    PakpakRiddle(
        level = 1,
        category = "Salam & Sapaan",
        clue1 = "Aku adalah ucapan paling akrab yang selalu menyapa tamu dan sahabat Pakpak.",
        clue2 = "Aku mengandung doa agar orang yang kusapa senantiasa sehat dan sejahtera.",
        clue3 = "Sapaanku berulang dua kata yang sama: N...-n....",
        answer = "Njuah-njuah",
        options = listOf("Njuah-njuah", "Lias ate", "Hanjar-hanjar", "Merkini"),
        explanation = "'Njuah-njuah' adalah salam khas masyarakat Pakpak yang bermakna semoga sehat dan diberkati selalu."
    ),
    PakpakRiddle(
        level = 1,
        category = "Satwa Pakpak",
        clue1 = "Di pagi hari aku berkokok membangunkan penghuni kuta dan bisa 'kabang' (terbang) rendah.",
        clue2 = "Aku sering muncul dalam kalimat sederhana: 'M... kabang.'",
        clue3 = "Bahasa Indonesianya adalah ayam.",
        answer = "Manuk",
        options = listOf("Manuk", "Babo", "Kambing", "Ikan"),
        explanation = "'Manuk' berarti ayam dalam kosakata satwa Pakpak."
    ),
    PakpakRiddle(
        level = 1,
        category = "Keluarga Pakpak",
        clue1 = "Dalam keluarga Pakpak, aku disapa dengan penuh hormat oleh cucu laki-laki maupun perempuan.",
        clue2 = "Pasanganku bernama Mpung Daberru.",
        clue3 = "Aku adalah ayah dari Bapa atau Inang.",
        answer = "Mpung Daholi",
        options = listOf("Mpung Daholi", "Puhun", "Patua", "Silih"),
        explanation = "'Mpung Daholi / Poli' adalah sebutan kakek, sedangkan 'Mpung Daberru' adalah nenek."
    ),
    // Level 2: Adat, Kuliner & Kearifan Lokal
    PakpakRiddle(
        level = 2,
        category = "Kuliner Tradisional",
        clue1 = "Aku adalah ikan sungai jurung berbumbu yang dibungkus daun sengkut.",
        clue2 = "Aku tidak digoreng di kuali, melainkan dimasak di bawah bara api.",
        clue3 = "Namaku diawali kata 'Ikan B...'.",
        answer = "Ikan Binennem",
        options = listOf("Ikan Binennem", "Ikan Binauh", "Gule Binauh", "Nakan Pagit"),
        explanation = "Ikan Binennem adalah sajian ikan jurung khas Pakpak yang dibungkus daun sengkut dan dimasak di bara api."
    ),
    PakpakRiddle(
        level = 2,
        category = "Struktur Adat",
        clue1 = "Kami berlima selalu hadir sebagai fondasi pembagian peran dalam setiap upacara adat Pakpak.",
        clue2 = "Anggotaku terdiri dari Sinina situan, penengah, sikedeken, Puang, dan Berru.",
        clue3 = "Namaku berarti lima kelompok kekerabatan utama Pakpak.",
        answer = "Sulang Silima",
        options = listOf("Sulang Silima", "Raja Ekuten", "Kerja Baik", "Menanda Tahun"),
        explanation = "Sulang Silima adalah sistem kekerabatan utama Pakpak yang mengatur keharmonisan peran adat."
    ),
    PakpakRiddle(
        level = 2,
        category = "Tradisi Lisan",
        clue1 = "Aku dinyanyikan di hutan sambil bekerja mengambil getah berharga di pohon kemenyan.",
        clue2 = "Isiku menyampaikan cerita, kerinduan, dan nasihat kehidupan secara lisan.",
        clue3 = "Namaku berupa kata ulang berawalan O atau Mer-.",
        answer = "Odong-odong",
        options = listOf("Odong-odong", "Mernangen", "Tatak Moccak", "Menoto"),
        explanation = "Odong-odong (Merodong-odong) adalah tradisi lisan Pakpak berupa nyanyian berpesan saat menyadap kemenyan."
    ),
    PakpakRiddle(
        level = 2,
        category = "Kuliner Tradisional",
        clue1 = "Aku bukan nasi, melainkan sambal pedas khas Pakpak yang harum menyengat.",
        clue2 = "Bahan utamaku adalah cabai yang dipadukan bersama irisan petai.",
        clue3 = "Namaku diawali 'Cina P...'.",
        answer = "Cina Pote",
        options = listOf("Cina Pote", "Cina Tuyung", "Cina Cenur", "Nditak Ndiraburen"),
        explanation = "Cina Pote adalah sambal cabai campur petai, berbeda dengan Cina Tuyung (terong) dan Cina Cenur (cikala)."
    ),
    // Level 3: Falsafah, Pustaka & Adat Luhur
    PakpakRiddle(
        level = 3,
        category = "Pustaka & Hukum Adat",
        clue1 = "Aku bukan rumah atau senjata, melainkan lembaran tertulis yang menyimpan kebijaksanaan.",
        clue2 = "Aku ditulis memakai aksara Pakpak dan dijadikan acuan hukum serta norma masyarakat.",
        clue3 = "Namaku terdiri dari 7 huruf berawalan L.",
        answer = "Lapihen",
        options = listOf("Lapihen", "Rabi Munduk", "Mejan", "Kuta"),
        explanation = "Lapihen adalah kitab atau buku bertuliskan aksara Pakpak yang memuat aturan adat dan norma masyarakat."
    ),
    PakpakRiddle(
        level = 3,
        category = "Upacara Pertanian",
        clue1 = "Aku diadakan seluruh warga kampung sebelum benih mulai ditanam di ladang.",
        clue2 = "Tujuanku memohon kesuburan tanah dan menandai dimulainya musim tanam baru.",
        clue3 = "Namaku bermakna 'menandai tahun'.",
        answer = "Menanda Tahun",
        options = listOf("Menanda Tahun", "Merkottas", "Merdohom", "Balik Ulbas"),
        explanation = "Menanda Tahun adalah upacara agraris masyarakat Pakpak menjelang dimulainya musim tanam."
    ),
    PakpakRiddle(
        level = 3,
        category = "Tata Bahasa Pakpak",
        clue1 = "Aku adalah imbuhan awal pendek dalam bahasa Pakpak yang sangat sering dipakai.",
        clue2 = "Jika menempel pada kata 'idi' atau 'dalan', artinya berubah menjadi mandi atau berjalan.",
        clue3 = "Bentuk awalanku terdiri dari tiga huruf: M-E-R.",
        answer = "Awalan mer-",
        options = listOf("Awalan mer-", "Awalan ter-", "Preposisi mi", "Preposisi i"),
        explanation = "Dalam morfologi Pakpak, awalan 'mer-' menyatakan melakukan aktivitas (contoh: meridi = mandi, merdalan = berjalan)."
    ),
    PakpakRiddle(
        level = 3,
        category = "Tarian & Bela Diri",
        clue1 = "Aku memadukan gerakan tangkas bela diri silat dan keindahan tari tradisional Pakpak.",
        clue2 = "Aku kerap ditampilkan di halaman upacara untuk menyambut tamu kehormatan.",
        clue3 = "Namaku terdiri dari dua kata: Tatak M....",
        answer = "Tatak Moccak",
        options = listOf("Tatak Moccak", "Tatak Mamuro", "Kinarik Tinali", "Merdohom"),
        explanation = "Tatak Moccak adalah tarian pencak silat tradisional Pakpak yang menampilkan ketangkasan serta penghormatan."
    )
)

@Composable
fun TekaTekiScreen(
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

    val gameSummary = uiState.gameSummaries["teka_teki"]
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
                                Text("❓ Teka-Teki Pakpak", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Pecahkan teka-teki dengan 3 lapis petunjuk! Semakin sedikit petunjuk dibuka, semakin tinggi skormu.",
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
                        1 -> "Alam & Kehidupan"
                        2 -> "Kuliner & Tradisi"
                        else -> "Falsafah & Bahasa"
                    }
                    val unlocked = level <= unlockedLevel
                    val completedKey = GplRepository.bonusGameLevelKey("teka_teki", level)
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
                                .testTag("tt_level_$level")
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
                                    Text("4 Teka-Teki Berjenjang + 3 Nyawa", style = MaterialTheme.typography.bodySmall, color = gplColors.textSecondary)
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
                                        )
                                    ) {
                                        Text(if (completed) "Ulangi" else "Pecahkan")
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
            val riddles = remember(level, replaySeed) {
                tekaTekiBank.filter { it.level == level }
                    .shuffled(kotlin.random.Random(replaySeed))
                    .mapIndexed { index, r ->
                        r.copy(
                            options = r.options.shuffled(
                                kotlin.random.Random(replaySeed + index + 1000)
                            )
                        )
                    }
            }
            var roundIdx by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var score by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var combo by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var lives by rememberSaveable(level, replaySeed) { mutableIntStateOf(3) }
            var correctCount by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var mistakes by rememberSaveable(level, replaySeed) { mutableIntStateOf(0) }
            var finished by rememberSaveable(level, replaySeed) { mutableStateOf(false) }
            var resultRecorded by rememberSaveable(level, replaySeed) { mutableStateOf(false) }
            var confettiTrigger by remember(level, replaySeed) { mutableIntStateOf(0) }
            var shakeTrigger by remember(level, replaySeed) { mutableIntStateOf(0) }

            var clueTier by rememberSaveable(level, replaySeed, roundIdx) { mutableIntStateOf(1) }
            var chosenOption by rememberSaveable(level, replaySeed, roundIdx) { mutableStateOf<String?>(null) }
            var hiddenOptions by rememberSaveable(level, replaySeed, roundIdx, stateSaver = stringSetSaver()) {
                mutableStateOf(setOf<String>())
            }
            val hintGuard = remember(level, replaySeed, roundIdx) { CoinActionTransactionGuard() }
            val hintInFlight by hintGuard.isInFlight.collectAsState()
            var showExitConfirm by rememberSaveable(level, replaySeed) { mutableStateOf(false) }

            val arenaKey = "tt:$level:$replaySeed"
            val initialBestScore = remember(arenaKey) { gameSummary?.bestScore ?: 0 }

            DisposableEffect(arenaKey, voiceOver) {
                voiceOver?.enterArena(arenaKey, finished)
                onDispose { voiceOver?.suspendArena(arenaKey) }
            }
            LaunchedEffect(arenaKey, finished, voiceOver) {
                voiceOver?.updateArenaFinished(arenaKey, finished)
            }
            LaunchedEffect(arenaKey, riddles.size, finished, voiceOver) {
                if (riddles.isNotEmpty() && !finished) {
                    voiceOver?.trigger(arenaKey, GplVoiceClip.TT_START, dedupKey = "start")
                }
            }

            val hasActiveProgress = !finished && riddles.isNotEmpty() && (
                roundIdx > 0 ||
                    correctCount > 0 ||
                    mistakes > 0 ||
                    chosenOption != null ||
                    clueTier > 1 ||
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

            LaunchedEffect(finished, level, replaySeed) {
                if (finished && riddles.isNotEmpty() && !resultRecorded) {
                    resultRecorded = true
                    val passed = lives > 0 && correctCount >= 2
                    val stars = when {
                        !passed -> 0
                        correctCount >= riddles.size && mistakes == 0 -> 3
                        correctCount >= 3 -> 2
                        else -> 1
                    }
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
                    .testTag("tt_arena_list")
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
                                    text = "Teka-Teki • Level $level",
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
                            progress = if (riddles.isEmpty()) 0f else (roundIdx + 1f) / riddles.size.toFloat()
                        )
                    }
                }

                if (finished || riddles.isEmpty()) {
                    val passed = lives > 0 && correctCount >= 2
                    val stars = when {
                        !passed -> 0
                        correctCount >= riddles.size && mistakes == 0 -> 3
                        correctCount >= 3 -> 2
                        else -> 1
                    }
                    item {
                        GplCenteredContainer {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = gplColors.surface),
                                border = BorderStroke(1.5.dp, gplColors.gold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tt_result_card")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                ) {
                                    Text(if (passed) "🪔" else "💪", style = MaterialTheme.typography.displaySmall)
                                    Text(
                                        text = when {
                                            lives <= 0 -> "Nyawa Lentera Habis!"
                                            passed -> "Teka-Teki Level $level Selesai!"
                                            else -> "Belum Tuntas — Coba Lagi!"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = gplColors.textPrimary
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    GplStarRatingRow(stars = stars, starSize = 32.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Skor: $score • Benar: $correctCount/${riddles.size}", style = MaterialTheme.typography.titleMedium, color = gplColors.brandAccent)
                                    Spacer(Modifier.height(8.dp))
                                    GplRewardBannerPill(
                                        xp = if (passed) 40 + stars * 15 else 15,
                                        coins = if (passed) 12 + stars * 6 else 3
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { replaySeed = kotlin.random.Random.nextInt() }, modifier = Modifier.weight(1f).height(48.dp)) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Ulangi")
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
                    val r = riddles[roundIdx]
                    item {
                        GplCenteredContainer {
                            GplShakeContainer(shakeKey = shakeTrigger) {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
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
                                            Surface(shape = RoundedCornerShape(50), color = gplColors.goldSoft) {
                                                Text(
                                                    text = "Teka-Teki ${roundIdx + 1}/${riddles.size} • ${r.category}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = gplColors.onGoldSoft,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text(
                                                text = "❤️".repeat(lives) + "🤍".repeat((3 - lives).coerceAtLeast(0)),
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.semantics {
                                                    contentDescription = "Sisa $lives dari 3 nyawa"
                                                }
                                            )
                                        }
                                        Spacer(Modifier.height(14.dp))

                                        ClueBanner(label = "Petunjuk 1", text = r.clue1, highlight = true)

                                        AnimatedVisibility(visible = clueTier >= 2) {
                                            Column {
                                                Spacer(Modifier.height(8.dp))
                                                ClueBanner(label = "Petunjuk 2", text = r.clue2, highlight = false)
                                            }
                                        }
                                        AnimatedVisibility(visible = clueTier >= 3) {
                                            Column {
                                                Spacer(Modifier.height(8.dp))
                                                ClueBanner(label = "Petunjuk 3 (Kunci)", text = r.clue3, highlight = true)
                                            }
                                        }

                                        if (chosenOption == null && clueTier < 3) {
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                if (clueTier < 2) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            clueTier = 2
                                                            onPlaySfx(GplSfx.TAP)
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.TT_CLUE_OPEN)
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("tt_clue2_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Petunjuk 2 (Gratis)")
                                                    }
                                                }
                                                 if (clueTier < 3) {
                                                    OutlinedButton(
                                                        enabled = chosenOption == null && !hintInFlight,
                                                        onClick = {
                                                            if (hintInFlight || chosenOption != null || clueTier >= 3) return@OutlinedButton
                                                            val snapLevel = level
                                                            val snapSeed = replaySeed
                                                            val snapRoundIdx = roundIdx
                                                            val cost = if (level == 1) 0 else 10
                                                            hintGuard.launchExclusive(
                                                                scope = scope,
                                                                onFailure = {
                                                                    notice = "Transaksi koin gagal diproses."
                                                                }
                                                            ) {
                                                                val ok = cost == 0 || onSpendCoins(cost, "Petunjuk 3 Teka-Teki")
                                                                if (!ok) {
                                                                    notice = "Koin tidak cukup (butuh 10 koin)."
                                                                    voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                                    return@launchExclusive
                                                                }
                                                                val stillValid = activeLevel == snapLevel &&
                                                                    replaySeed == snapSeed &&
                                                                    roundIdx == snapRoundIdx &&
                                                                    !finished &&
                                                                    chosenOption == null &&
                                                                    clueTier < 3
                                                                if (stillValid) {
                                                                    clueTier = 3
                                                                    onPlaySfx(GplSfx.TAP)
                                                                    voiceOver?.trigger(arenaKey, GplVoiceClip.TT_CLUE_OPEN)
                                                                } else if (cost > 0) {
                                                                    onEarnCoins(cost, "Pengembalian Petunjuk Teka-Teki")
                                                                    notice = "Soal berubah saat memproses petunjuk. Koin dikembalikan."
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("tt_clue3_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (level == 1) "Petunjuk 3 (Gratis)" else "Petunjuk 3 (10)")
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(14.dp))
                                        r.options.forEachIndexed { idx, opt ->
                                            if (opt in hiddenOptions) return@forEachIndexed
                                            val locked = chosenOption != null
                                            val isRight = opt == r.answer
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
                                                        chosenOption = opt
                                                        if (isRight) {
                                                            combo++
                                                            correctCount++
                                                            val clueBonus = (4 - clueTier) * 25
                                                            score += 100 + combo * 20 + clueBonus
                                                            onPlaySfx(if (combo >= 3) GplSfx.COMBO else GplSfx.CORRECT)
                                                            voiceOver?.trigger(
                                                                arenaKey = arenaKey,
                                                                clip = if (combo >= 3) GplVoiceClip.COMMON_PRAISE_COMBO else GplVoiceClip.correctVariant(roundIdx + score)
                                                            )
                                                        } else {
                                                            combo = 0
                                                            mistakes++
                                                            val nextLives = (lives - 1).coerceAtLeast(0)
                                                            lives = nextLives
                                                            shakeTrigger++
                                                            onPlaySfx(GplSfx.WRONG)
                                                            if (nextLives <= 0) {
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.TT_LIVES_EMPTY, dedupKey = "tt_lives_empty")
                                                            } else {
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.wrongVariant(roundIdx + mistakes))
                                                            }
                                                        }
                                                    }
                                                    .testTag("tt_option_$idx")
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
                                            val elimUsed = hiddenOptions.isNotEmpty()
                                            Spacer(Modifier.height(8.dp))
                                            OutlinedButton(
                                                enabled = !elimUsed && chosenOption == null && !hintInFlight,
                                                onClick = {
                                                    if (hintInFlight || chosenOption != null) return@OutlinedButton
                                                    if (hiddenOptions.isNotEmpty()) {
                                                        notice = "Bantuan eliminasi sudah digunakan pada teka-teki ini."
                                                        return@OutlinedButton
                                                    }
                                                    val wrongs = r.options.filter { it != r.answer && it !in hiddenOptions }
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
                                                        if (onSpendCoins(15, "50:50 Teka-Teki")) {
                                                            val stillValid = activeLevel == snapLevel &&
                                                                replaySeed == snapSeed &&
                                                                roundIdx == snapRoundIdx &&
                                                                !finished &&
                                                                chosenOption == null &&
                                                                hiddenOptions.isEmpty()
                                                            if (stillValid) {
                                                                hiddenOptions = hiddenOptions + wrongs.take(2)
                                                                onPlaySfx(GplSfx.TAP)
                                                                voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_HINT_USED, dedupKey = "tt_hint_r$snapRoundIdx")
                                                            } else {
                                                                onEarnCoins(15, "Pengembalian 50:50 Teka-Teki")
                                                                notice = "Soal berubah saat memproses eliminasi. Koin dikembalikan."
                                                            }
                                                        } else {
                                                            notice = "Koin tidak cukup (butuh 15 koin)."
                                                            voiceOver?.trigger(arenaKey, GplVoiceClip.COMMON_COINS_INSUFFICIENT)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("tt_elim_btn")
                                            ) {
                                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (elimUsed) "2 Jawaban Sudah Dieliminasi" else "Eliminasi 2 Jawaban Salah (15 Koin)")
                                            }
                                        }

                                        AnimatedVisibility(visible = chosenOption != null) {
                                            val isRight = chosenOption == r.answer
                                            val fbColor = if (isRight) gplColors.success else gplColors.error
                                            val outOfLives = lives <= 0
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
                                                            text = if (isRight) "Tebakan Benar: ${r.answer}" else "Belum tepat. Jawaban: ${r.answer}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = fbColor
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = r.explanation,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = gplColors.textPrimary
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                Button(
                                                    onClick = {
                                                        if (outOfLives || roundIdx + 1 >= riddles.size) {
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
                                                        .testTag("tt_next_button")
                                                ) {
                                                    Text(if (outOfLives || roundIdx + 1 >= riddles.size) "Lihat Hasil" else "Teka-Teki Berikutnya")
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
                    message = "Kamu sudah berada di teka-teki ${roundIdx + 1}/${riddles.size}. Jika keluar sekarang, progres ronde ini akan direset.",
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
            testTag = "tt_notice_banner",
            onDismiss = { notice = null },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ClueBanner(
    label: String,
    text: String,
    highlight: Boolean
) {
    val gplColors = LocalGplColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) gplColors.goldSoft else gplColors.surfaceAlt,
        border = BorderStroke(1.dp, if (highlight) gplColors.gold.copy(alpha = 0.5f) else gplColors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) gplColors.onGoldSoft else gplColors.brandAccent
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = if (highlight) gplColors.onGoldSoft else gplColors.textPrimary
            )
        }
    }
}
